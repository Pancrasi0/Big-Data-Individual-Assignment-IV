package bigdata.matmul.benchmark;

import bigdata.matmul.distributed.DistributedTimings;
import bigdata.matmul.distributed.PayloadEstimate;
import java.util.Optional;

/** One line of {@code raw_measurements.csv}. Columns that do not apply to a row are left empty. */
public record MeasurementRow(
        RunConfiguration configuration,
        Phase phase,
        int repetition,
        long timeNanos,
        Optional<DistributedTimings> breakdown,
        NetworkSnapshot network,
        Optional<MemorySample> memory,
        double checksum,
        Verification verification,
        RunStatus status) {

    public static final long ABSENT = -1L;

    public static final String HEADER = String.join(",",
            "method", "environment", "launch", "n", "workers", "threads_per_worker", "total_threads", "machines",
            "seed", "numeric_type", "rep", "phase", "time_ns",
            "distribute_ns", "compute_ns", "collect_ns", "worker_compute_min_ns", "worker_compute_max_ns",
            "payload_sent_bytes", "payload_received_bytes",
            "net_loopback_bytes", "net_external_rx_bytes", "net_external_tx_bytes",
            "node", "est_storage_bytes", "heap_used_bytes", "rss_kb", "peak_rss_kb", "threads", "peak_threads",
            "checksum", "verified", "status");

    private static final String NUMERIC_TYPE = "double";
    private static final String EMPTY = "";
    private static final int NO_REPETITION = 0;
    private static final String SEPARATOR = ",";

    public static MeasurementRow timed(RunConfiguration configuration, Phase phase, int repetition, long timeNanos,
            double checksum, RunStatus status) {
        return new MeasurementRow(configuration, phase, repetition, timeNanos, Optional.empty(),
                NetworkSnapshot.UNAVAILABLE, Optional.empty(), checksum, Verification.NOT_APPLICABLE, status);
    }

    public static MeasurementRow distributedTimed(RunConfiguration configuration, Phase phase, int repetition,
            DistributedTimings timings, NetworkSnapshot network, double checksum, RunStatus status) {
        return new MeasurementRow(configuration, phase, repetition, timings.totalNanos(), Optional.of(timings),
                network, Optional.empty(), checksum, Verification.NOT_APPLICABLE, status);
    }

    public static MeasurementRow setup(RunConfiguration configuration, long setupNanos) {
        return new MeasurementRow(configuration, Phase.SETUP, NO_REPETITION, setupNanos, Optional.empty(),
                NetworkSnapshot.UNAVAILABLE, Optional.empty(), Double.NaN, Verification.NOT_APPLICABLE, RunStatus.OK);
    }

    public static MeasurementRow verification(RunConfiguration configuration, Verification verification,
            double checksum) {
        return new MeasurementRow(configuration, Phase.VERIFY, NO_REPETITION, ABSENT, Optional.empty(),
                NetworkSnapshot.UNAVAILABLE, Optional.empty(), checksum, verification, RunStatus.OK);
    }

    public static MeasurementRow memory(RunConfiguration configuration, MemorySample sample) {
        return new MeasurementRow(configuration, Phase.MEMORY, NO_REPETITION, ABSENT, Optional.empty(),
                NetworkSnapshot.UNAVAILABLE, Optional.of(sample), Double.NaN, Verification.NOT_APPLICABLE,
                RunStatus.OK);
    }

    public static MeasurementRow skipped(RunConfiguration configuration, RunStatus status) {
        return new MeasurementRow(configuration, Phase.MULTIPLY, NO_REPETITION, ABSENT, Optional.empty(),
                NetworkSnapshot.UNAVAILABLE, Optional.empty(), Double.NaN, Verification.NOT_APPLICABLE, status);
    }

    public String toCsvLine() {
        return String.join(SEPARATOR, configurationColumns(), measurementColumns(), breakdownColumns(),
                payloadColumns(), networkColumns(), memoryColumns(), resultColumns());
    }

    private String configurationColumns() {
        final RunConfiguration c = configuration;
        return String.join(SEPARATOR,
                c.method(),
                c.context().environment(),
                Integer.toString(c.context().launch()),
                Integer.toString(c.size()),
                c.isDistributed() ? Integer.toString(c.workers()) : EMPTY,
                Integer.toString(c.threadsPerWorker()),
                Integer.toString(c.totalThreads()),
                Integer.toString(c.machines()),
                Long.toString(c.context().seed()),
                NUMERIC_TYPE);
    }

    private String measurementColumns() {
        return String.join(SEPARATOR,
                repetition > NO_REPETITION ? Integer.toString(repetition) : EMPTY,
                phase.csvName(),
                optional(timeNanos));
    }

    private String breakdownColumns() {
        return String.join(SEPARATOR,
                breakdown.map(t -> Long.toString(t.distributeNanos())).orElse(EMPTY),
                breakdown.map(t -> Long.toString(t.computeNanos())).orElse(EMPTY),
                breakdown.map(t -> Long.toString(t.collectNanos())).orElse(EMPTY),
                breakdown.map(t -> Long.toString(t.minWorkerComputeNanos())).orElse(EMPTY),
                breakdown.map(t -> Long.toString(t.maxWorkerComputeNanos())).orElse(EMPTY));
    }

    private String payloadColumns() {
        if (breakdown.isEmpty()) {
            return String.join(SEPARATOR, EMPTY, EMPTY);
        }
        return String.join(SEPARATOR,
                Long.toString(PayloadEstimate.sentBytes(configuration.size(), configuration.workers())),
                Long.toString(PayloadEstimate.receivedBytes(configuration.size())));
    }

    private String networkColumns() {
        return String.join(SEPARATOR,
                optional(network.loopbackBytes()),
                optional(network.externalReceivedBytes()),
                optional(network.externalTransmittedBytes()));
    }

    private String memoryColumns() {
        return String.join(SEPARATOR,
                memory.map(MemorySample::node).orElse(EMPTY),
                memory.map(m -> optional(m.estimatedStorageBytes())).orElse(EMPTY),
                memory.map(m -> optional(m.heapUsedBytes())).orElse(EMPTY),
                memory.map(m -> optional(m.residentKilobytes())).orElse(EMPTY),
                memory.map(m -> optional(m.peakResidentKilobytes())).orElse(EMPTY),
                memory.map(m -> Integer.toString(m.liveThreads())).orElse(EMPTY),
                memory.map(m -> Integer.toString(m.peakThreads())).orElse(EMPTY));
    }

    private String resultColumns() {
        return String.join(SEPARATOR,
                Double.isNaN(checksum) ? EMPTY : Double.toString(checksum),
                verification.csvName(),
                status.name());
    }

    private static String optional(long value) {
        return isAbsent(value) ? EMPTY : Long.toString(value);
    }

    private static boolean isAbsent(long value) {
        return value < 0;
    }
}
