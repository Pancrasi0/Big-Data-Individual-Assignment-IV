package bigdata.matmul.benchmark;

import bigdata.matmul.distributed.ClusterSettings;
import java.util.List;

/**
 * Settings of the distributed benchmark, run by the coordinator.
 *
 * @param workerCounts       numbers of workers to use; a run with W workers uses the first W in the member order
 * @param threadsPerWorker   threads each worker uses for its block
 * @param clusterWaitSeconds how long to wait for the workers to join before giving up
 */
public record CoordinatorSettings(MeasurementSettings measurement, ClusterSettings cluster,
        List<Integer> workerCounts, int threadsPerWorker, long clusterWaitSeconds) {

    public static final List<Integer> DEFAULT_WORKER_COUNTS = List.of(1);
    public static final int DEFAULT_THREADS_PER_WORKER = 1;
    public static final long DEFAULT_CLUSTER_WAIT_SECONDS = 120L;

    private static final int MIN_WORKERS = 1;
    private static final int MIN_THREADS = 1;

    public CoordinatorSettings {
        workerCounts = workerCounts.stream().sorted().distinct().toList();
        Requirements.require(!workerCounts.isEmpty(), "at least one worker count is required");
        Requirements.require(workerCounts.stream().allMatch(count -> count >= MIN_WORKERS),
                "worker counts must be >= " + MIN_WORKERS);
        Requirements.require(threadsPerWorker >= MIN_THREADS, "threads per worker must be >= " + MIN_THREADS);
        Requirements.require(clusterWaitSeconds > 0, "the cluster wait must be positive");
    }

    public int largestWorkerCount() {
        return workerCounts.get(workerCounts.size() - 1);
    }
}
