package bigdata.matmul.benchmark;

import bigdata.matmul.validation.Tolerance;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Writes {@code environment.txt}: hardware, OS, JVM and the measurement settings of the first process. */
public final class EnvironmentReport {

    private static final String AFFINITY_VARIABLE = "MATMUL_CPU_AFFINITY";
    private static final String NO_AFFINITY = "none";
    private static final String MANUAL_FIELD = "FILL IN";

    private final SystemInfo systemInfo;

    public EnvironmentReport(SystemInfo systemInfo) {
        this.systemInfo = systemInfo;
    }

    public void writeIfAbsent(Path file, MeasurementSettings settings, long idleHeapBytes, List<String> modeEntries)
            throws IOException {
        if (!Files.exists(file)) {
            final List<String> lines = new ArrayList<>(machineLines(idleHeapBytes));
            lines.addAll(settingLines(settings));
            lines.addAll(modeEntries);
            lines.add(entry("other_load_on_machine", MANUAL_FIELD));
            Files.write(file, lines);
        }
    }

    public static String entry(String key, Object value) {
        return key + " = " + value;
    }

    private List<String> machineLines(long idleHeapBytes) {
        final Runtime runtime = Runtime.getRuntime();
        return List.of(
                entry("timestamp_utc", Instant.now()),
                entry("host_name", systemInfo.hostName()),
                entry("java.version", System.getProperty("java.version")),
                entry("java.vm.name", System.getProperty("java.vm.name")),
                entry("java.vendor", System.getProperty("java.vendor")),
                entry("jvm_input_arguments", ManagementFactory.getRuntimeMXBean().getInputArguments()),
                entry("os.name", System.getProperty("os.name")),
                entry("os.version", System.getProperty("os.version")),
                entry("os.arch", System.getProperty("os.arch")),
                entry("cpu_model", systemInfo.cpuModel()),
                entry("physical_cores_per_socket", systemInfo.physicalCoresPerSocket()),
                entry("logical_processors", runtime.availableProcessors()),
                entry("total_ram_bytes", systemInfo.totalRamBytes()),
                entry("jvm_max_heap_bytes", runtime.maxMemory()),
                entry("idle_live_heap_bytes_at_start", idleHeapBytes),
                entry("cpu_scaling_governor", systemInfo.scalingGovernor()),
                entry("cpu_affinity", System.getenv().getOrDefault(AFFINITY_VARIABLE, NO_AFFINITY)),
                entry("hazelcast_version", HazelcastJarInfo.version()),
                entry("hazelcast_jar", HazelcastJarInfo.location()),
                entry("hazelcast_jar_sha256", HazelcastJarInfo.sha256()));
    }

    private List<String> settingLines(MeasurementSettings settings) {
        return List.of(
                entry("environment_label", settings.environment()),
                entry("seed_a_b", settings.seed() + ", " + settings.secondMatrixSeed()),
                entry("value_range", "uniform [1, 2), java.util.Random"),
                entry("numeric_type", "double (64-bit)"),
                entry("warmup_runs", settings.warmupRuns()),
                entry("measured_repetitions", settings.repetitions()),
                entry("max_seconds_per_multiplication", settings.maxSecondsPerMultiplication()),
                entry("memory_budget_mb", settings.memoryBudgetMegabytes()),
                entry("timer", "System.nanoTime (monotonic)"),
                entry("tolerance", "abs " + Tolerance.ABSOLUTE + ", rel " + Tolerance.RELATIVE),
                entry("compiler_flags", "javac --release 21 (see scripts/build.sh)"));
    }
}
