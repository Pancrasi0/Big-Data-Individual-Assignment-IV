package bigdata.matmul.benchmark;

import java.nio.file.Path;
import java.util.List;

/** Settings shared by the single-JVM benchmark and the distributed benchmark. */
public record MeasurementSettings(
        List<Integer> sizes,
        int warmupRuns,
        int repetitions,
        long seed,
        double maxSecondsPerMultiplication,
        long memoryBudgetMegabytes,
        Path outputDirectory,
        String environment,
        int launch) {

    public static final int MAX_MATRIX_SIZE = (int) Math.sqrt(Integer.MAX_VALUE);
    public static final List<Integer> DEFAULT_SIZES = List.of(500, 1000);
    public static final int DEFAULT_WARMUP_RUNS = 2;
    public static final int DEFAULT_REPETITIONS = 5;
    public static final long DEFAULT_SEED = 42L;
    public static final double DEFAULT_MAX_SECONDS = 240.0;
    public static final long DEFAULT_MEMORY_BUDGET_MEGABYTES = 3072L;
    public static final Path DEFAULT_OUTPUT_DIRECTORY = Path.of("results");
    public static final String DEFAULT_ENVIRONMENT = "unlabelled";
    public static final int DEFAULT_LAUNCH = 1;

    private static final String RESULTS_FILE_NAME = "raw_measurements.csv";
    private static final String ENVIRONMENT_FILE_NAME = "environment.txt";
    private static final long SECOND_MATRIX_SEED_OFFSET = 1L;
    private static final long VERIFICATION_SEED_OFFSET = 7L;
    private static final int MIN_SIZE = 1;
    private static final int MIN_REPETITIONS = 1;
    private static final int MIN_WARMUP_RUNS = 0;
    private static final int MIN_LAUNCH = 1;

    public MeasurementSettings {
        sizes = sizes.stream().sorted().distinct().toList();
        Requirements.require(!sizes.isEmpty(), "at least one matrix size is required");
        Requirements.require(sizes.stream().allMatch(size -> size >= MIN_SIZE && size <= MAX_MATRIX_SIZE),
                "matrix sizes must be in [" + MIN_SIZE + ", " + MAX_MATRIX_SIZE + "]");
        Requirements.require(warmupRuns >= MIN_WARMUP_RUNS, "warm-up runs must be >= " + MIN_WARMUP_RUNS);
        Requirements.require(repetitions >= MIN_REPETITIONS, "repetitions must be >= " + MIN_REPETITIONS);
        Requirements.require(maxSecondsPerMultiplication > 0, "the time budget must be positive");
        Requirements.require(memoryBudgetMegabytes > 0, "the memory budget must be positive");
        Requirements.require(!environment.isBlank(), "the environment label must not be empty");
        Requirements.require(launch >= MIN_LAUNCH, "the launch number must be >= " + MIN_LAUNCH);
    }

    public long secondMatrixSeed() {
        return seed + SECOND_MATRIX_SEED_OFFSET;
    }

    public long verificationSeed() {
        return seed + VERIFICATION_SEED_OFFSET;
    }

    public Path resultsFile() {
        return outputDirectory.resolve(RESULTS_FILE_NAME);
    }

    public Path environmentFile() {
        return outputDirectory.resolve(ENVIRONMENT_FILE_NAME);
    }

    public RunContext runContext() {
        return new RunContext(environment, launch, seed);
    }
}
