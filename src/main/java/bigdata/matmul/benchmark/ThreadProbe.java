package bigdata.matmul.benchmark;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;

/**
 * Threads of the current JVM: the live count now and the peak since the JVM started. They include the threads
 * that libraries create internally (Hazelcast's network, operation and housekeeping threads, the JVM's own).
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
