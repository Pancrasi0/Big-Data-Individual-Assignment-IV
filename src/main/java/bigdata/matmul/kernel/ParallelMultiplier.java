package bigdata.matmul.kernel;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The parallel method of Assignment 3: the rows are split into contiguous, balanced chunks, one task per thread,
 * on a fixed pool (static scheduling). Each thread writes only its own rows of C.
 */
public final class ParallelMultiplier implements MatrixMultiplier {

    private static final long KEEP_ALIVE_MILLIS = 0L;
    private static final int MIN_THREAD_COUNT = 1;
    private static final String THREAD_NAME_PREFIX = "matmul-thread-";

    private final int threadCount;
    private final ThreadPoolExecutor executor;

    public ParallelMultiplier(int threadCount) {
        if (threadCount < MIN_THREAD_COUNT) {
            throw new IllegalArgumentException("threadCount must be >= " + MIN_THREAD_COUNT);
        }
        this.threadCount = threadCount;
        this.executor = new ThreadPoolExecutor(threadCount, threadCount, KEEP_ALIVE_MILLIS,
                TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), daemonThreads());
        this.executor.prestartAllCoreThreads();
    }

    @Override
    public void multiplyRows(double[] aRows, double[] b, double[] cRows, int rowCount, int size) {
        final List<Callable<Void>> tasks = new ArrayList<>(threadCount);
        for (RowRange rows : RowPartitioner.partition(rowCount, threadCount)) {
            tasks.add(() -> {
                IkjRowKernel.multiplyRows(aRows, b, cRows, size, rows);
                return null;
            });
        }
        awaitAll(tasks);
    }

    private void awaitAll(List<Callable<Void>> tasks) {
        try {
            for (Future<Void> future : executor.invokeAll(tasks)) {
                future.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for worker threads", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A worker thread failed", e.getCause());
        }
    }

    private static ThreadFactory daemonThreads() {
        final AtomicInteger counter = new AtomicInteger();
        return task -> {
            final Thread thread = new Thread(task, THREAD_NAME_PREFIX + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
