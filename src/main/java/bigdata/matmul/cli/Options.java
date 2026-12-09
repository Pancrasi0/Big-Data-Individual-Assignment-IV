package bigdata.matmul.cli;

import java.util.HashSet;
import java.util.Set;

/** Command-line option names, grouped by the modes that accept them. */
public final class Options {

    public static final String SIZES = "--sizes";
    public static final String WARMUP = "--warmup";
    public static final String REPS = "--reps";
    public static final String SEED = "--seed";
    public static final String MAX_SECONDS = "--max-seconds";
    public static final String MEMORY_BUDGET = "--mem-budget-mb";
    public static final String OUT_DIR = "--out-dir";
    public static final String ENVIRONMENT = "--environment";
    public static final String LAUNCH = "--launch";

    public static final String VARIANTS = "--variants";
    public static final String THREADS = "--threads";

    public static final String CLUSTER_NAME = "--cluster-name";
    public static final String MEMBERS = "--members";
    public static final String PORT = "--port";
    public static final String BIND = "--bind";

    public static final String WORKERS = "--workers";
    public static final String WORKER_THREADS = "--worker-threads";
    public static final String CLUSTER_WAIT = "--cluster-wait-seconds";

    static final Set<String> MEASUREMENT = Set.of(SIZES, WARMUP, REPS, SEED, MAX_SECONDS, MEMORY_BUDGET, OUT_DIR,
            ENVIRONMENT, LAUNCH);
    static final Set<String> CLUSTER = Set.of(CLUSTER_NAME, MEMBERS, PORT, BIND);
    static final Set<String> LOCAL = union(MEASUREMENT, Set.of(VARIANTS, THREADS));
    static final Set<String> COORDINATOR = union(union(MEASUREMENT, CLUSTER),
            Set.of(WORKERS, WORKER_THREADS, CLUSTER_WAIT));

    private Options() {
    }

    private static Set<String> union(Set<String> first, Set<String> second) {
        final Set<String> all = new HashSet<>(first);
        all.addAll(second);
        return Set.copyOf(all);
    }
}
