package bigdata.matmul.distributed;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import java.io.PrintStream;
import java.util.concurrent.CountDownLatch;

/** A worker: one Hazelcast cluster member that stores blocks and multiplies them when the coordinator asks. */
public final class WorkerNode {

    private static final int STOP_SIGNALS = 1;

    private final ClusterSettings settings;
    private final PrintStream out;

    public WorkerNode(ClusterSettings settings, PrintStream out) {
        this.settings = settings;
        this.out = out;
    }

    /** Starts the member and blocks until the JVM is asked to stop (Ctrl+C or SIGTERM). */
    public void runUntilStopped() throws InterruptedException {
        final HazelcastInstance member = start();
        final CountDownLatch stopped = new CountDownLatch(STOP_SIGNALS);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            member.shutdown();
            stopped.countDown();
        }));
        stopped.await();
    }

    public HazelcastInstance start() {
        HazelcastLogging.showWarningsOnly();
        final HazelcastInstance member = Hazelcast.newHazelcastInstance(HazelcastConfigFactory.memberConfig(settings));
        out.printf("Worker started at %s (cluster '%s', %d member(s) now). Stop it with Ctrl+C.%n",
                member.getCluster().getLocalMember().getAddress(), settings.clusterName(),
                member.getCluster().getMembers().size());
        out.flush();
        return member;
    }
}
