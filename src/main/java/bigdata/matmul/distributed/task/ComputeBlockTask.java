package bigdata.matmul.distributed.task;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.HazelcastInstanceAware;
import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.io.IOException;
import java.util.concurrent.Callable;

/**
 * Computation phase: the worker multiplies the rows of A it holds by B, keeps its rows of C, and returns the time
 * its kernel took, measured on the worker with {@code System.nanoTime}.
 */
public final class ComputeBlockTask implements Callable<Long>, IdentifiedDataSerializable, HazelcastInstanceAware {

    private String jobKey;
    private int threadsPerWorker;
    private transient HazelcastInstance instance;

    public ComputeBlockTask() {
    }

    public ComputeBlockTask(String jobKey, int threadsPerWorker) {
        this.jobKey = jobKey;
        this.threadsPerWorker = threadsPerWorker;
    }

    @Override
    public Long call() {
        final WorkerState state = WorkerState.of(instance);
        final WorkerJob job = state.job(jobKey);
        final long start = System.nanoTime();
        state.multiplierFor(threadsPerWorker).multiplyRows(job.aRows(), job.b(), job.cRows(), job.rowCount(),
                job.size());
        return System.nanoTime() - start;
    }

    @Override
    public void setHazelcastInstance(HazelcastInstance hazelcastInstance) {
        this.instance = hazelcastInstance;
    }

    @Override
    public void writeData(ObjectDataOutput out) throws IOException {
        out.writeString(jobKey);
        out.writeInt(threadsPerWorker);
    }

    @Override
    public void readData(ObjectDataInput in) throws IOException {
        jobKey = in.readString();
        threadsPerWorker = in.readInt();
    }

    @Override
    public int getFactoryId() {
        return MatmulSerialization.FACTORY_ID;
    }

    @Override
    public int getClassId() {
        return MatmulSerialization.COMPUTE_BLOCK;
    }
}
