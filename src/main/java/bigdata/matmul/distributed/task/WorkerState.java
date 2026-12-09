package bigdata.matmul.distributed.task;

import bigdata.matmul.kernel.MatrixMultiplier;
import bigdata.matmul.kernel.MultiplierFactory;
import com.hazelcast.core.HazelcastInstance;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * State that a worker keeps between tasks, stored in the user context of its own Hazelcast instance: the jobs it
 * holds and one multiplier per thread count (so a thread pool is created once, during the warm-up runs).
 */
final class WorkerState {

    private static final String JOBS_KEY = "matmul.jobs";
    private static final String MULTIPLIERS_KEY = "matmul.multipliers";

    private final Map<String, WorkerJob> jobs;
    private final Map<Integer, MatrixMultiplier> multipliers;

    private WorkerState(Map<String, WorkerJob> jobs, Map<Integer, MatrixMultiplier> multipliers) {
        this.jobs = jobs;
        this.multipliers = multipliers;
    }

    @SuppressWarnings("unchecked")
    static WorkerState of(HazelcastInstance instance) {
        final Map<String, Object> context = instance.getUserContext();
        final Map<String, WorkerJob> jobs = (Map<String, WorkerJob>) context.computeIfAbsent(JOBS_KEY,
                key -> new ConcurrentHashMap<String, WorkerJob>());
        final Map<Integer, MatrixMultiplier> multipliers = (Map<Integer, MatrixMultiplier>) context
                .computeIfAbsent(MULTIPLIERS_KEY, key -> new ConcurrentHashMap<Integer, MatrixMultiplier>());
        return new WorkerState(jobs, multipliers);
    }

    void store(String jobKey, WorkerJob job) {
        jobs.put(jobKey, job);
    }

    WorkerJob job(String jobKey) {
        final WorkerJob job = jobs.get(jobKey);
        if (job == null) {
            throw new IllegalStateException("This worker holds no data for job " + jobKey);
        }
        return job;
    }

    WorkerJob remove(String jobKey) {
        final WorkerJob job = job(jobKey);
        jobs.remove(jobKey);
        return job;
    }

    int releaseAllJobs() {
        final int released = jobs.size();
        jobs.clear();
        return released;
    }

    MatrixMultiplier multiplierFor(int threadsPerWorker) {
        return multipliers.computeIfAbsent(threadsPerWorker, new MultiplierFactory()::createForWorker);
    }
}
