package bigdata.matmul.benchmark;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;

/**
 * Java threads of the current JVM: the live count now and the peak since the JVM started. They include the threads
 * that libraries create internally (Hazelcast's network, operation and housekeeping threads) and the JVM's own Java
 * threads, but not its native garbage-collection and JIT-compilation threads, which are not Java threads.
 */
public final class ThreadProbe {

    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();

    public int liveThreads() {
        return threads.getThreadCount();
    }

    public int peakThreads() {
        return threads.getPeakThreadCount();
    }
}
