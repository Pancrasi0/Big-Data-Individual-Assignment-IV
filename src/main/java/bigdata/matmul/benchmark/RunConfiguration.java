package bigdata.matmul.benchmark;

import bigdata.matmul.kernel.MultiplierSpec;

/**
 * One measured configuration: a method, a matrix size and the resources it uses.
 *
 * @param workers          number of distributed workers (cluster members); {@link #NO_WORKERS} for the single-JVM
 *                         methods
 * @param threadsPerWorker threads used inside each worker, or by the single-JVM method
 * @param machines         number of distinct machines that run the computation
 */
public record RunConfiguration(String method, int size, int workers, int threadsPerWorker, int machines,
        RunContext context) {

    public static final String DISTRIBUTED_METHOD = "ikj_distributed";
    public static final int NO_WORKERS = 0;

    private static final int SINGLE_MACHINE = 1;

    public static RunConfiguration local(MultiplierSpec spec, int size, RunContext context) {
        return new RunConfiguration(spec.variant().methodName(), size, NO_WORKERS, spec.threadCount(),
                SINGLE_MACHINE, context);
    }

    public static RunConfiguration distributed(int size, int workers, int threadsPerWorker, int machines,
            RunContext context) {
        return new RunConfiguration(DISTRIBUTED_METHOD, size, workers, threadsPerWorker, machines, context);
    }

    public boolean isDistributed() {
        return workers != NO_WORKERS;
    }

    public int totalThreads() {
        return isDistributed() ? workers * threadsPerWorker : threadsPerWorker;
    }

    public String label() {
        return isDistributed()
                ? method + "(workers=" + workers + ", threads/worker=" + threadsPerWorker + ", machines=" + machines
                        + ")"
                : method + "(threads=" + threadsPerWorker + ")";
    }
}
