package bigdata.matmul.benchmark;

/**
 * Memory and threads of one process (the single JVM, the coordinator or one worker). The memory quantities differ
 * and must not be compared as equals: estimated array storage, live heap after GC, current and peak resident set
 * size. The thread counts include the threads that libraries and the JVM create internally.
 */
public record MemorySample(String node, long estimatedStorageBytes, long heapUsedBytes, long residentKilobytes,
        long peakResidentKilobytes, int liveThreads, int peakThreads) {
}
