package bigdata.matmul.distributed;

import com.hazelcast.client.HazelcastClient;
import com.hazelcast.cluster.Member;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.IExecutorService;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The coordinator's connection to the cluster. The coordinator is a Hazelcast <em>client</em>: it holds no
 * cluster data and runs no tasks, it only sends blocks to the workers and collects the results.
 */
public final class ClusterConnection implements AutoCloseable {

    private static final long POLL_MILLIS = 200L;

    private final HazelcastInstance client;
    private final MemberOrdering ordering;
    private final long setupNanos;

    private ClusterConnection(HazelcastInstance client, MemberOrdering ordering, long setupNanos) {
        this.client = client;
        this.ordering = ordering;
        this.setupNanos = setupNanos;
    }

    /** Connects and waits until at least {@code requiredWorkers} workers are members of the cluster. */
    public static ClusterConnection open(ClusterSettings settings, int requiredWorkers, long timeoutSeconds) {
        HazelcastLogging.showWarningsOnly();
        final long start = System.nanoTime();
        final HazelcastInstance client = HazelcastClient.newHazelcastClient(
                HazelcastConfigFactory.clientConfig(settings));
        final long deadline = start + TimeUnit.SECONDS.toNanos(timeoutSeconds);
        while (memberCount(client) < requiredWorkers) {
            if (System.nanoTime() > deadline) {
                final int found = memberCount(client);
                client.shutdown();
                throw new IllegalStateException("Only " + found + " of " + requiredWorkers
                        + " workers joined within " + timeoutSeconds + " s");
            }
            pause();
        }
        return new ClusterConnection(client, new MemberOrdering(settings.memberAddresses()),
                System.nanoTime() - start);
    }

    /** Time from starting the client until enough workers were visible (cluster setup, not timed elsewhere). */
    public long setupNanos() {
        return setupNanos;
    }

    public List<Member> orderedWorkers() {
        return ordering.order(List.copyOf(client.getCluster().getMembers()));
    }

    public IExecutorService executor() {
        return client.getExecutorService(HazelcastConfigFactory.EXECUTOR_NAME);
    }

    private static int memberCount(HazelcastInstance client) {
        return client.getCluster().getMembers().size();
    }

    private static void pause() {
        try {
            Thread.sleep(POLL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for workers", e);
        }
    }

    @Override
    public void close() {
        client.shutdown();
    }
}
