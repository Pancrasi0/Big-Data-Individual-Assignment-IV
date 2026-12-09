package bigdata.matmul.benchmark;

/**
 * Memory of one process (the single JVM, the coordinator or one worker). These quantities differ and must not be
 * compared as equals: estimated array storage, live heap after GC, current and peak resident set size.
 */
public record MemorySample(String node, long estimatedStorageBytes, long heapUsedBytes, long residentKilobytes,
        long peakResidentKilobytes) {
}
