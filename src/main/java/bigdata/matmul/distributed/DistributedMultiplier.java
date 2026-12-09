package bigdata.matmul.distributed;

import bigdata.matmul.data.RowBlocks;
import bigdata.matmul.distributed.task.CollectBlockTask;
import bigdata.matmul.distributed.task.ComputeBlockTask;
import bigdata.matmul.distributed.task.ReleaseJobsTask;
import bigdata.matmul.distributed.task.StoreBlockTask;
import bigdata.matmul.distributed.task.WorkerReport;
import bigdata.matmul.distributed.task.WorkerReportTask;
import bigdata.matmul.kernel.RowPartitioner;
import bigdata.matmul.kernel.RowRange;
import com.hazelcast.cluster.Member;
import com.hazelcast.core.IExecutorService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Row-block distributed multiplication, run from the coordinator.
 *
 * <p>The rows of A are split into W contiguous, balanced blocks, one per worker; every worker also receives the
 * whole of B. Each worker computes its rows of C = A·B with the kernel of Assignment 3 and returns them. Three
 * phases, each ended by a barrier: distribute, compute, collect.
 */
public final class DistributedMultiplier {

    private static final String JOB_KEY_PREFIX = "job-";

    private final IExecutorService executor;
    private final List<Member> workers;
    private final int threadsPerWorker;
    private final AtomicLong jobCounter = new AtomicLong();

    public DistributedMultiplier(IExecutorService executor, List<Member> workers, int threadsPerWorker) {
        if (workers.isEmpty()) {
            throw new IllegalArgumentException("at least one worker is required");
        }
        this.executor = executor;
        this.workers = List.copyOf(workers);
        this.threadsPerWorker = threadsPerWorker;
    }

    public DistributedTimings multiply(double[] a, double[] b, double[] c, int size) {
        final String jobKey = nextJobKey();
        final List<RowRange> blocks = RowPartitioner.partition(size, workers.size());
        final long start = System.nanoTime();
        distribute(jobKey, a, b, blocks, size);
        final long distributed = System.nanoTime();
        final List<Long> workerComputeNanos = compute(jobKey);
        final long computed = System.nanoTime();
        collect(jobKey, c, blocks, size);
        final long collected = System.nanoTime();
        return new DistributedTimings(distributed - start, computed - distributed, collected - computed,
                min(workerComputeNanos), max(workerComputeNanos));
    }

    /** Sends the data of one multiplication to the workers and leaves it there (used to measure their memory). */
    public String distributeOnly(double[] a, double[] b, int size) {
        final String jobKey = nextJobKey();
        distribute(jobKey, a, b, RowPartitioner.partition(size, workers.size()), size);
        return jobKey;
    }

    public List<WorkerReport> workerReports() {
        final List<Future<WorkerReport>> futures = new ArrayList<>();
        for (Member worker : workers) {
            futures.add(executor.submitToMember(new WorkerReportTask(), worker));
        }
        return awaitAll(futures);
    }

    public void releaseAllJobs() {
        final List<Future<Integer>> futures = new ArrayList<>();
        for (Member worker : workers) {
            futures.add(executor.submitToMember(new ReleaseJobsTask(), worker));
        }
        awaitAll(futures);
    }

    public List<Member> workers() {
        return workers;
    }

    private void distribute(String jobKey, double[] a, double[] b, List<RowRange> blocks, int size) {
        final List<Future<Boolean>> futures = new ArrayList<>(workers.size());
        for (int index = 0; index < workers.size(); index++) {
            final RowRange rows = blocks.get(index);
            final StoreBlockTask task = new StoreBlockTask(jobKey, rows.length(), size,
                    RowBlocks.copyRows(a, rows, size), b);
            futures.add(executor.submitToMember(task, workers.get(index)));
        }
        awaitAll(futures);
    }

    private List<Long> compute(String jobKey) {
        final List<Future<Long>> futures = new ArrayList<>(workers.size());
        for (Member worker : workers) {
            futures.add(executor.submitToMember(new ComputeBlockTask(jobKey, threadsPerWorker), worker));
        }
        return awaitAll(futures);
    }

    private void collect(String jobKey, double[] c, List<RowRange> blocks, int size) {
        final List<Future<double[]>> futures = new ArrayList<>(workers.size());
        for (Member worker : workers) {
            futures.add(executor.submitToMember(new CollectBlockTask(jobKey), worker));
        }
        final List<double[]> cBlocks = awaitAll(futures);
        for (int index = 0; index < workers.size(); index++) {
            RowBlocks.placeRows(c, cBlocks.get(index), blocks.get(index), size);
        }
    }

    private String nextJobKey() {
        return JOB_KEY_PREFIX + jobCounter.incrementAndGet();
    }

    private static <T> List<T> awaitAll(List<Future<T>> futures) {
        final List<T> results = new ArrayList<>(futures.size());
        try {
            for (Future<T> future : futures) {
                results.add(future.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the workers", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A worker task failed: " + e.getCause(), e.getCause());
        }
        return results;
    }

    private static long min(List<Long> values) {
        return values.stream().mapToLong(Long::longValue).min().orElseThrow();
    }

    private static long max(List<Long> values) {
        return values.stream().mapToLong(Long::longValue).max().orElseThrow();
    }
}
