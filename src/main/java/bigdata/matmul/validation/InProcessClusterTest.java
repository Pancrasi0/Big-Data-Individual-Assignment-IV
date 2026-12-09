package bigdata.matmul.validation;

import bigdata.matmul.distributed.ClusterConnection;
import bigdata.matmul.distributed.ClusterSettings;
import bigdata.matmul.distributed.DistributedMultiplier;
import bigdata.matmul.distributed.HazelcastLogging;
import bigdata.matmul.distributed.WorkerNode;
import com.hazelcast.cluster.Member;
import com.hazelcast.core.HazelcastInstance;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Starts a small cluster inside this JVM (its own cluster name and ports, so it does not join running workers),
 * and runs the cluster validation with 1 to {@link #WORKERS} workers and 1 or 2 threads per worker. This checks
 * the Hazelcast set-up and the serialization on one machine before any real run.
 */
public final class InProcessClusterTest {

    private static final int WORKERS = 3;
    private static final int[] THREADS_PER_WORKER = {1, 2};
    private static final String CLUSTER_NAME = "matmul-a4-selftest";
    private static final String LOOPBACK = "127.0.0.1";
    private static final int PORT = 5901;
    private static final long CLUSTER_WAIT_SECONDS = 60L;
    private static final int FIRST_WORKER = 0;
    private static final int MIN_WORKERS = 1;

    private final PrintStream out;

    public InProcessClusterTest(PrintStream out) {
        this.out = out;
    }

    public boolean run() {
        final ClusterSettings settings = new ClusterSettings(CLUSTER_NAME, List.of(LOOPBACK), PORT,
                Optional.of(LOOPBACK));
        final List<HazelcastInstance> members = startMembers(settings);
        try (ClusterConnection connection = ClusterConnection.open(settings, WORKERS, CLUSTER_WAIT_SECONDS)) {
            return validateEveryLayout(connection);
        } finally {
            HazelcastLogging.showErrorsOnly();
            members.forEach(HazelcastInstance::shutdown);
        }
    }

    private List<HazelcastInstance> startMembers(ClusterSettings settings) {
        final List<HazelcastInstance> members = new ArrayList<>();
        for (int worker = 0; worker < WORKERS; worker++) {
            members.add(new WorkerNode(settings, out).start());
        }
        return members;
    }

    private boolean validateEveryLayout(ClusterConnection connection) {
        final List<Member> workers = connection.orderedWorkers();
        final ClusterValidation validation = new ClusterValidation(out);
        boolean allPassed = true;
        for (int workerCount = MIN_WORKERS; workerCount <= WORKERS; workerCount++) {
            for (int threads : THREADS_PER_WORKER) {
                final DistributedMultiplier multiplier = new DistributedMultiplier(connection.executor(),
                        workers.subList(FIRST_WORKER, workerCount), threads);
                allPassed &= validation.run(multiplier, "(in-process, " + workerCount + " worker(s), " + threads
                        + " thread(s) each)");
            }
        }
        return allPassed;
    }
}
