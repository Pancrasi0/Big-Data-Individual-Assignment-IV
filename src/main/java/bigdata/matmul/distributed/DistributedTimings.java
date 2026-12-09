package bigdata.matmul.distributed;

/**
 * Wall-clock times of the three phases of one distributed multiplication, measured on the coordinator. The phases
 * are separated by barriers (the coordinator waits for every worker before starting the next phase), so they do
 * not overlap and add up to the end-to-end time. The worker times are measured by each worker around its kernel.
 */
public record DistributedTimings(long distributeNanos, long computeNanos, long collectNanos,
        long minWorkerComputeNanos, long maxWorkerComputeNanos) {

    public long totalNanos() {
        return distributeNanos + computeNanos + collectNanos;
    }
}
