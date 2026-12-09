package bigdata.matmul.kernel;

public final class MultiplierFactory {

    private static final int SINGLE_THREAD = 1;

    public MatrixMultiplier create(MultiplierSpec spec) {
        return switch (spec.variant()) {
            case BASIC -> new BasicMultiplier();
            case SEQUENTIAL -> new SequentialMultiplier();
            case PARALLEL -> new ParallelMultiplier(spec.threadCount());
        };
    }

    /**
     * The kernel a distributed worker runs on its block: the sequential kernel for one thread, the parallel
     * method of Assignment 3 otherwise.
     */
    public MatrixMultiplier createForWorker(int threadsPerWorker) {
        return usesOneThread(threadsPerWorker) ? create(MultiplierSpec.sequential())
                : create(MultiplierSpec.parallel(threadsPerWorker));
    }

    private static boolean usesOneThread(int threadCount) {
        return threadCount == SINGLE_THREAD;
    }
}
