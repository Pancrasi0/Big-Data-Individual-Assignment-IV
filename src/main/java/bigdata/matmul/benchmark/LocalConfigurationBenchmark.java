package bigdata.matmul.benchmark;

import bigdata.matmul.kernel.MatrixMultiplier;
import bigdata.matmul.kernel.MultiplierFactory;
import bigdata.matmul.kernel.MultiplierSpec;
import bigdata.matmul.validation.FreivaldsVerifier;
import java.lang.ref.Reference;

/** Measures one single-JVM configuration: warm-up runs, measured repetitions, verification and memory. */
final class LocalConfigurationBenchmark {

    private static final String SINGLE_JVM_NODE = "single_jvm";
    private static final int FIRST_RUN = 1;

    private final MeasurementSettings settings;
    private final MultiplierFactory factory;
    private final BudgetPolicy budget;
    private final ResultSink sink;
    private final MemoryProbe memoryProbe;
    private final ThreadProbe threadProbe = new ThreadProbe();

    LocalConfigurationBenchmark(MeasurementSettings settings, MultiplierFactory factory, BudgetPolicy budget,
            ResultSink sink, MemoryProbe memoryProbe) {
        this.settings = settings;
        this.factory = factory;
        this.budget = budget;
        this.sink = sink;
        this.memoryProbe = memoryProbe;
    }

    boolean run(MultiplierSpec spec, double[] a, double[] b, int size) {
        final RunConfiguration configuration = RunConfiguration.local(spec, size, settings.runContext());
        try (MatrixMultiplier multiplier = factory.create(spec)) {
            final double[] c = new double[size * size];
            final Runnable task = () -> multiplier.multiply(a, b, c, size);
            final boolean withinBudget = runWarmup(configuration, task) && runMeasured(configuration, task, c);
            recordVerification(configuration, a, b, c);
            recordMemory(configuration);
            Reference.reachabilityFence(a);
            Reference.reachabilityFence(b);
            Reference.reachabilityFence(c);
            return withinBudget;
        } catch (OutOfMemoryError error) {
            sink.write(MeasurementRow.skipped(configuration, RunStatus.OOM));
            return false;
        }
    }

    private boolean runWarmup(RunConfiguration configuration, Runnable task) {
        for (int run = FIRST_RUN; run <= settings.warmupRuns(); run++) {
            final long nanos = MonotonicTimer.measureNanos(task);
            final RunStatus status = budget.statusFor(nanos);
            sink.write(MeasurementRow.timed(configuration, Phase.WARMUP, run, nanos, Double.NaN, status));
            if (status != RunStatus.OK) {
                return false;
            }
        }
        return true;
    }

    private boolean runMeasured(RunConfiguration configuration, Runnable task, double[] c) {
        for (int repetition = FIRST_RUN; repetition <= settings.repetitions(); repetition++) {
            final long nanos = MonotonicTimer.measureNanos(task);
            final double checksum = Checksum.of(c);
            final RunStatus status = budget.statusFor(nanos);
            sink.write(MeasurementRow.timed(configuration, Phase.MULTIPLY, repetition, nanos, checksum, status));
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

    private void recordMemory(RunConfiguration configuration) {
        sink.write(MeasurementRow.memory(configuration, new MemorySample(SINGLE_JVM_NODE,
                StorageEstimate.bytes(configuration.size()), memoryProbe.liveHeapBytesAfterGc(),
                memoryProbe.currentResidentKilobytes(), memoryProbe.peakResidentKilobytes(),
                threadProbe.liveThreads(), threadProbe.peakThreads())));
    }
}
