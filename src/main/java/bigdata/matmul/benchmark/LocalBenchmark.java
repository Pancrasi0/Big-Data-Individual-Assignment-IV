package bigdata.matmul.benchmark;

import bigdata.matmul.data.MatrixGenerator;
import bigdata.matmul.kernel.MultiplierFactory;
import bigdata.matmul.kernel.MultiplierSpec;
import bigdata.matmul.validation.SelfTest;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The single-JVM baselines: the basic method of Assignment 1 and the sequential and parallel methods of
 * Assignment 3, measured with the same protocol as the distributed method.
 */
public final class LocalBenchmark {

    private final LocalSettings settings;
    private final PrintStream out;

    public LocalBenchmark(LocalSettings settings, PrintStream out) {
        this.settings = settings;
        this.out = out;
    }

    /** Returns false, without measuring anything, if the self-tests fail. */
    public boolean run() throws IOException {
        final MeasurementSettings measurement = settings.measurement();
        Files.createDirectories(measurement.outputDirectory());
        final MultiplierFactory factory = new MultiplierFactory();
        if (!new SelfTest(out, factory).run()) {
            return false;
        }
        final MemoryProbe memoryProbe = new MemoryProbe();
        new EnvironmentReport(new SystemInfo()).writeIfAbsent(measurement.environmentFile(), measurement,
                memoryProbe.liveHeapBytesAfterGc(), List.of(EnvironmentReport.entry("timed_region",
                        "one multiplication call; inputs and output array created outside; zero-fill of C inside "
                                + "the kernel; thread pool created and started outside; task submission and join "
                                + "inside")));
        try (CsvResultWriter writer = new CsvResultWriter(measurement.resultsFile())) {
            final BudgetPolicy budget = new BudgetPolicy(measurement, Runtime.getRuntime().maxMemory());
            measureAll(new LocalConfigurationBenchmark(measurement, factory, budget, writer, memoryProbe),
                    budget, writer);
        }
        out.printf("Raw measurements: %s (sink=%s)%n", measurement.resultsFile(), Checksum.sinkValue());
        return true;
    }

    private void measureAll(LocalConfigurationBenchmark configurationBenchmark, BudgetPolicy budget,
            ResultSink sink) {
        final MeasurementSettings measurement = settings.measurement();
        final List<MultiplierSpec> specs = settings.multiplierSpecs();
        final Set<MultiplierSpec> stopped = new HashSet<>();
        for (int size : measurement.sizes()) {
            if (!budget.allowsStorage(StorageEstimate.bytes(size))) {
                specs.forEach(spec -> recordSkipped(sink, spec, size, RunStatus.SKIPPED_MEMORY_BUDGET));
                continue;
            }
            final double[] a = MatrixGenerator.random(size, measurement.seed());
            final double[] b = MatrixGenerator.random(size, measurement.secondMatrixSeed());
            for (MultiplierSpec spec : specs) {
                if (stopped.contains(spec)) {
                    recordSkipped(sink, spec, size, RunStatus.SKIPPED_TIME_BUDGET);
                } else if (configurationBenchmark.run(spec, a, b, size)) {
                    out.printf("  n=%d %s done%n", size, spec.label());
                } else {
                    stopped.add(spec);
                    out.printf("  n=%d %s stopped (time budget or memory failure)%n", size, spec.label());
                }
            }
        }
    }

    private void recordSkipped(ResultSink sink, MultiplierSpec spec, int size, RunStatus status) {
        sink.write(MeasurementRow.skipped(RunConfiguration.local(spec, size, settings.measurement().runContext()),
                status));
        out.printf("  n=%d %s skipped (%s)%n", size, spec.label(), status);
    }
}
