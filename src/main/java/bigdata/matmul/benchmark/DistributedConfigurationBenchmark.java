package bigdata.matmul.benchmark;

import bigdata.matmul.distributed.DistributedMultiplier;
import bigdata.matmul.distributed.DistributedTimings;
import bigdata.matmul.distributed.PayloadEstimate;
import bigdata.matmul.distributed.task.WorkerReport;
import bigdata.matmul.kernel.RowPartitioner;
import bigdata.matmul.kernel.RowRange;
import bigdata.matmul.validation.FreivaldsVerifier;
import com.hazelcast.cluster.Member;
import java.lang.ref.Reference;
import java.util.List;

/**
 * Measures one distributed configuration (size, workers, threads per worker): warm-up runs, measured repetitions
 * with the phase breakdown and the network counters, verification of the result, and the memory of the
 * coordinator and of every worker while it holds its data.
 */
final class DistributedConfigurationBenchmark {

    private static final String COORDINATOR_NODE = "coordinator";
    private static final String WORKER_NODE_PREFIX = "worker-";
    private static final String NODE_ADDRESS_SEPARATOR = "@";
    private static final String HOST_PORT_SEPARATOR = ":";
    private static final int FIRST_RUN = 1;
    private static final int FIRST_WORKER_NUMBER = 1;

    private final MeasurementSettings settings;
    private final BudgetPolicy budget;
    private final ResultSink sink;
    private final MemoryProbe memoryProbe;
    private final ThreadProbe threadProbe = new ThreadProbe();
    private final NetworkCounters networkCounters;

    DistributedConfigurationBenchmark(MeasurementSettings settings, BudgetPolicy budget, ResultSink sink,
            MemoryProbe memoryProbe, NetworkCounters networkCounters) {
        this.settings = settings;
        this.budget = budget;
        this.sink = sink;
        this.memoryProbe = memoryProbe;
        this.networkCounters = networkCounters;
    }

    /** Returns false if the configuration exceeded its budget or failed, so larger sizes are skipped. */
    boolean run(RunConfiguration configuration, DistributedMultiplier multiplier, double[] a, double[] b) {
        final int size = configuration.size();
        try {
            final double[] c = new double[size * size];
            final boolean withinBudget = runWarmup(configuration, multiplier, a, b, c)
                    && runMeasured(configuration, multiplier, a, b, c);
            recordVerification(configuration, a, b, c);
            recordMemory(configuration, multiplier, a, b);
            Reference.reachabilityFence(c);
            return withinBudget;
        } catch (OutOfMemoryError error) {
            sink.write(MeasurementRow.skipped(configuration, RunStatus.OOM));
            return false;
        } catch (IllegalStateException failure) {
            System.err.println("WARNING: " + configuration.label() + " n=" + size + " failed: " + failure.getMessage());
            sink.write(MeasurementRow.skipped(configuration, RunStatus.WORKER_FAILED));
            releaseQuietly(multiplier);
            return false;
        }
    }

    private boolean runWarmup(RunConfiguration configuration, DistributedMultiplier multiplier, double[] a,
            double[] b, double[] c) {
        for (int run = FIRST_RUN; run <= settings.warmupRuns(); run++) {
            final NetworkSnapshot before = networkCounters.read();
            final DistributedTimings timings = multiplier.multiply(a, b, c, configuration.size());
            final NetworkSnapshot traffic = networkCounters.read().since(before);
            final RunStatus status = budget.statusFor(timings.totalNanos());
            sink.write(MeasurementRow.distributedTimed(configuration, Phase.WARMUP, run, timings, traffic,
                    Double.NaN, status));
            if (status != RunStatus.OK) {
                return false;
            }
        }
        return true;
    }

    private boolean runMeasured(RunConfiguration configuration, DistributedMultiplier multiplier, double[] a,
            double[] b, double[] c) {
        for (int repetition = FIRST_RUN; repetition <= settings.repetitions(); repetition++) {
            final NetworkSnapshot before = networkCounters.read();
            final DistributedTimings timings = multiplier.multiply(a, b, c, configuration.size());
            final NetworkSnapshot traffic = networkCounters.read().since(before);
            final double checksum = Checksum.of(c);
            final RunStatus status = budget.statusFor(timings.totalNanos());
            sink.write(MeasurementRow.distributedTimed(configuration, Phase.MULTIPLY, repetition, timings, traffic,
                    checksum, status));
            if (status != RunStatus.OK) {
                return false;
            }
        }
        return true;
    }

    private void recordVerification(RunConfiguration configuration, double[] a, double[] b, double[] c) {
        final int size = configuration.size();
        final boolean passed = FreivaldsVerifier.accepts(a, b, c, size, settings.verificationSeed());
        if (!passed) {
            System.err.println("WARNING: verification FAILED for " + configuration.label() + " n=" + size);
        }
        sink.write(MeasurementRow.verification(configuration, Verification.of(passed), Checksum.of(c)));
    }

    /** The workers are measured while they hold the data of one multiplication (sent again, untimed). */
    private void recordMemory(RunConfiguration configuration, DistributedMultiplier multiplier, double[] a,
            double[] b) {
        final int size = configuration.size();
        sink.write(MeasurementRow.memory(configuration, new MemorySample(COORDINATOR_NODE,
                StorageEstimate.bytes(size), memoryProbe.liveHeapBytesAfterGc(),
                memoryProbe.currentResidentKilobytes(), memoryProbe.peakResidentKilobytes(),
                threadProbe.liveThreads(), threadProbe.peakThreads())));
        multiplier.distributeOnly(a, b, size);
        final List<WorkerReport> reports = multiplier.workerReports();
        multiplier.releaseAllJobs();
        final List<RowRange> blocks = RowPartitioner.partition(size, multiplier.workers().size());
        for (int index = 0; index < reports.size(); index++) {
            sink.write(MeasurementRow.memory(configuration, workerSample(multiplier.workers().get(index),
                    index, reports.get(index), PayloadEstimate.workerStorageBytes(size, blocks.get(index).length()))));
        }
    }

    private static MemorySample workerSample(Member worker, int index, WorkerReport report, long storageBytes) {
        final String node = WORKER_NODE_PREFIX + (index + FIRST_WORKER_NUMBER) + NODE_ADDRESS_SEPARATOR
                + worker.getAddress().getHost() + HOST_PORT_SEPARATOR + worker.getAddress().getPort();
        return new MemorySample(node, storageBytes, report.heapUsedAfterGcBytes(), report.residentKilobytes(),
                report.peakResidentKilobytes(), report.liveThreads(), report.peakThreads());
    }

    private static void releaseQuietly(DistributedMultiplier multiplier) {
        try {
            multiplier.releaseAllJobs();
        } catch (RuntimeException ignored) {
            // The worker may be gone; there is nothing left to release then.
        }
    }
}
