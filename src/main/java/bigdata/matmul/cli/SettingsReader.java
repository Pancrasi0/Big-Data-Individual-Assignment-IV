package bigdata.matmul.cli;

import bigdata.matmul.benchmark.CoordinatorSettings;
import bigdata.matmul.benchmark.LocalSettings;
import bigdata.matmul.benchmark.MeasurementSettings;
import bigdata.matmul.distributed.ClusterSettings;
import bigdata.matmul.kernel.Variant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Turns the options of a command line into the settings record of its mode, applying the defaults. */
public final class SettingsReader {

    private static final List<String> DEFAULT_VARIANTS = List.of("basic", "sequential", "parallel");
    private static final List<Integer> DEFAULT_THREAD_COUNTS = List.of(1, 2, 4);

    private SettingsReader() {
    }

    public static LocalSettings local(CommandLine commandLine) {
        return new LocalSettings(measurement(commandLine), variants(commandLine),
                commandLine.integers(Options.THREADS, DEFAULT_THREAD_COUNTS));
    }

    public static CoordinatorSettings coordinator(CommandLine commandLine) {
        return new CoordinatorSettings(measurement(commandLine), cluster(commandLine),
                commandLine.integers(Options.WORKERS, CoordinatorSettings.DEFAULT_WORKER_COUNTS),
                commandLine.integer(Options.WORKER_THREADS, CoordinatorSettings.DEFAULT_THREADS_PER_WORKER),
                commandLine.longValue(Options.CLUSTER_WAIT, CoordinatorSettings.DEFAULT_CLUSTER_WAIT_SECONDS));
    }

    public static ClusterSettings cluster(CommandLine commandLine) {
        return new ClusterSettings(
                commandLine.text(Options.CLUSTER_NAME, ClusterSettings.DEFAULT_CLUSTER_NAME),
                commandLine.strings(Options.MEMBERS, ClusterSettings.DEFAULT_MEMBER_ADDRESSES),
                commandLine.integer(Options.PORT, ClusterSettings.DEFAULT_PORT),
                commandLine.optionalText(Options.BIND));
    }

    private static MeasurementSettings measurement(CommandLine commandLine) {
        return new MeasurementSettings(
                commandLine.integers(Options.SIZES, MeasurementSettings.DEFAULT_SIZES),
                commandLine.integer(Options.WARMUP, MeasurementSettings.DEFAULT_WARMUP_RUNS),
                commandLine.integer(Options.REPS, MeasurementSettings.DEFAULT_REPETITIONS),
                commandLine.longValue(Options.SEED, MeasurementSettings.DEFAULT_SEED),
                commandLine.decimal(Options.MAX_SECONDS, MeasurementSettings.DEFAULT_MAX_SECONDS),
                commandLine.longValue(Options.MEMORY_BUDGET, MeasurementSettings.DEFAULT_MEMORY_BUDGET_MEGABYTES),
                commandLine.path(Options.OUT_DIR, MeasurementSettings.DEFAULT_OUTPUT_DIRECTORY),
                commandLine.text(Options.ENVIRONMENT, MeasurementSettings.DEFAULT_ENVIRONMENT),
                commandLine.integer(Options.LAUNCH, MeasurementSettings.DEFAULT_LAUNCH));
    }

    private static Set<Variant> variants(CommandLine commandLine) {
        return commandLine.strings(Options.VARIANTS, DEFAULT_VARIANTS).stream()
                .map(Variant::fromText)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Variant.class)));
    }
}
