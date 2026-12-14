package bigdata.matmul.benchmark;

import bigdata.matmul.data.MatrixGenerator;
import bigdata.matmul.distributed.ClusterConnection;
import bigdata.matmul.distributed.DistributedMultiplier;
import bigdata.matmul.distributed.task.WorkerReport;
import bigdata.matmul.kernel.MultiplierFactory;
import bigdata.matmul.validation.ClusterValidation;
import bigdata.matmul.validation.SelfTest;
import com.hazelcast.cluster.Member;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * The coordinator's session: connect to the workers, validate the distributed result on the real cluster, then
 * measure every (size, worker count) configuration.
 */
public final class DistributedBenchmark {

    private static final String WORKERS_FILE_NAME = "workers.txt";
    private static final int FIRST_WORKER = 0;
    private static final int FIRST_SIZE = 0;
    private static final int WORKER_NUMBER_OFFSET = 1;
    private static final String WORKER_LINE_PREFIX = "worker-";
    private static final String WORKER_LINE_SEPARATOR = " ";
    private static final String ADDRESS_SEPARATOR = " : ";
    private static final double NANOS_PER_SECOND = TimeUnit.SECONDS.toNanos(1);

    private final CoordinatorSettings settings;
    private final PrintStream out;

    public DistributedBenchmark(CoordinatorSettings settings, PrintStream out) {
        this.settings = settings;
        this.out = out;
    }

    /** Returns false, without measuring anything, if a self-test or the cluster validation fails. */
    public boolean run() throws IOException {
        final MeasurementSettings measurement = settings.measurement();
        Files.createDirectories(measurement.outputDirectory());
        if (!new SelfTest(out, new MultiplierFactory()).run()) {
            return false;
        }
        try (ClusterConnection connection = ClusterConnection.open(settings.cluster(),
                settings.largestWorkerCount(), settings.clusterWaitSeconds())) {
            final List<Member> orderedWorkers = connection.orderedWorkers();
            out.printf("Connected to %d worker(s) in %.2f s: %s%n", orderedWorkers.size(),
                    connection.setupNanos() / NANOS_PER_SECOND,
                    orderedWorkers);
            final Map<Integer, DistributedMultiplier> multipliers = multipliersByWorkerCount(connection,
                    orderedWorkers);
            if (!validateOnCluster(multipliers)) {
                return false;
            }
            writeEnvironment(multipliers.get(settings.largestWorkerCount()), connection.setupNanos());
            try (CsvResultWriter writer = new CsvResultWriter(measurement.resultsFile())) {
                recordSetup(writer, multipliers, connection.setupNanos());
                measureAll(writer, multipliers);
            }
        }
        out.printf("Raw measurements: %s (sink=%s)%n", measurement.resultsFile(), Checksum.sinkValue());
        return true;
    }

    private Map<Integer, DistributedMultiplier> multipliersByWorkerCount(ClusterConnection connection,
            List<Member> orderedWorkers) {
        final Map<Integer, DistributedMultiplier> multipliers = new LinkedHashMap<>();
        for (int workerCount : settings.workerCounts()) {
            multipliers.put(workerCount, new DistributedMultiplier(connection.executor(),
                    orderedWorkers.subList(FIRST_WORKER, workerCount), settings.threadsPerWorker()));
        }
        return multipliers;
    }

    private boolean validateOnCluster(Map<Integer, DistributedMultiplier> multipliers) {
        final ClusterValidation validation = new ClusterValidation(out);
        boolean allPassed = true;
        for (Map.Entry<Integer, DistributedMultiplier> entry : multipliers.entrySet()) {
            entry.getValue().releaseAllJobs();
            allPassed &= validation.run(entry.getValue(), "(" + entry.getKey() + " worker(s), "
                    + settings.threadsPerWorker() + " thread(s) each)");
        }
        if (!allPassed) {
            System.err.println("Cluster validation failed: refusing to benchmark.");
        }
        return allPassed;
    }

    private void measureAll(ResultSink sink, Map<Integer, DistributedMultiplier> multipliers) {
        final MeasurementSettings measurement = settings.measurement();
        final BudgetPolicy budget = new BudgetPolicy(measurement, Runtime.getRuntime().maxMemory());
        final DistributedConfigurationBenchmark configurationBenchmark = new DistributedConfigurationBenchmark(
                measurement, budget, sink, new MemoryProbe(), new NetworkCounters());
        final List<Integer> stopped = new ArrayList<>();
        for (int size : measurement.sizes()) {
            if (!budget.allowsStorage(StorageEstimate.bytes(size))) {
                multipliers.forEach((workers, multiplier) -> recordSkipped(sink,
                        configuration(size, multiplier), RunStatus.SKIPPED_MEMORY_BUDGET));
                continue;
            }
            final double[] a = MatrixGenerator.random(size, measurement.seed());
            final double[] b = MatrixGenerator.random(size, measurement.secondMatrixSeed());
            for (Map.Entry<Integer, DistributedMultiplier> entry : multipliers.entrySet()) {
                final RunConfiguration configuration = configuration(size, entry.getValue());
                if (stopped.contains(entry.getKey())) {
                    recordSkipped(sink, configuration, RunStatus.SKIPPED_TIME_BUDGET);
                } else if (configurationBenchmark.run(configuration, entry.getValue(), a, b)) {
                    out.printf("  n=%d %s done%n", size, configuration.label());
                } else {
                    stopped.add(entry.getKey());
                    out.printf("  n=%d %s stopped (time budget or failure)%n", size, configuration.label());
                }
            }
        }
    }

    private RunConfiguration configuration(int size, DistributedMultiplier multiplier) {
        return RunConfiguration.distributed(size, multiplier.workers().size(), settings.threadsPerWorker(),
                distinctHosts(multiplier.workers()), settings.measurement().runContext());
    }

    private static int distinctHosts(List<Member> workers) {
        return (int) workers.stream().map(worker -> worker.getAddress().getHost()).distinct().count();
    }

    private void recordSetup(ResultSink sink, Map<Integer, DistributedMultiplier> multipliers, long setupNanos) {
        final DistributedMultiplier largest = multipliers.get(settings.largestWorkerCount());
        sink.write(MeasurementRow.setup(configuration(settings.measurement().sizes().get(FIRST_SIZE), largest),
                setupNanos));
    }

    private void recordSkipped(ResultSink sink, RunConfiguration configuration, RunStatus status) {
        sink.write(MeasurementRow.skipped(configuration, status));
        out.printf("  n=%d %s skipped (%s)%n", configuration.size(), configuration.label(), status);
    }

    private void writeEnvironment(DistributedMultiplier allWorkers, long setupNanos) throws IOException {
        final MeasurementSettings measurement = settings.measurement();
        new EnvironmentReport(new SystemInfo()).writeIfAbsent(measurement.environmentFile(), measurement,
                new MemoryProbe().liveHeapBytesAfterGc(), List.of(
                        EnvironmentReport.entry("role", "coordinator (Hazelcast client; holds A, B and C)"),
                        EnvironmentReport.entry("cluster_name", settings.cluster().clusterName()),
                        EnvironmentReport.entry("member_addresses", settings.cluster().memberAddresses()),
                        EnvironmentReport.entry("worker_counts", settings.workerCounts()),
                        EnvironmentReport.entry("threads_per_worker", settings.threadsPerWorker()),
                        EnvironmentReport.entry("cluster_setup_seconds_first_launch",
                                setupNanos / NANOS_PER_SECOND),
                        EnvironmentReport.entry("partitioning", "rows of A in W contiguous balanced blocks, one "
                                + "per worker; B sent whole to every worker; each worker returns its rows of C"),
                        EnvironmentReport.entry("timed_region", "end-to-end on the coordinator = distribute "
                                + "(copy row blocks, serialize, send, worker stores) + compute (worker kernels; "
                                + "barrier) + collect (workers send C blocks, coordinator places them into C); "
                                + "inputs generated and cluster formed outside")));
        writeWorkerDescriptions(allWorkers);
    }

    /**
     * Adds to {@code workers.txt} every worker it does not describe yet. The coordinator runs once per worker count,
     * so a run with more workers must add the workers that earlier runs did not use.
     */
    private void writeWorkerDescriptions(DistributedMultiplier allWorkers) throws IOException {
        final Path file = settings.measurement().outputDirectory().resolve(WORKERS_FILE_NAME);
        final List<String> described = Files.exists(file) ? Files.readAllLines(file) : List.of();
        final List<WorkerReport> reports = allWorkers.workerReports();
        final List<String> missing = new ArrayList<>();
        for (int index = 0; index < reports.size(); index++) {
            final String line = workerDescription(index, allWorkers.workers().get(index), reports.get(index));
            if (!isDescribed(described, allWorkers.workers().get(index))) {
                missing.add(line);
            }
        }
        Files.write(file, missing, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static String workerDescription(int index, Member worker, WorkerReport report) {
        return WORKER_LINE_PREFIX + (index + WORKER_NUMBER_OFFSET) + WORKER_LINE_SEPARATOR + worker.getAddress()
                + ADDRESS_SEPARATOR + report.describeMachine();
    }

    private static boolean isDescribed(List<String> described, Member worker) {
        final String address = WORKER_LINE_SEPARATOR + worker.getAddress() + ADDRESS_SEPARATOR;
        return described.stream().anyMatch(line -> line.contains(address));
    }
}
