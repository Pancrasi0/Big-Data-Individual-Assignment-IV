package bigdata.matmul.distributed.task;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.HazelcastInstanceAware;
import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.io.IOException;
import java.util.concurrent.Callable;

/** Collection phase: returns the worker's rows of C to the coordinator and frees the job on the worker. */
public final class CollectBlockTask implements Callable<double[]>, IdentifiedDataSerializable,
        HazelcastInstanceAware {

    private String jobKey;
    private transient HazelcastInstance instance;

    public CollectBlockTask() {
    }

    public CollectBlockTask(String jobKey) {
        this.jobKey = jobKey;
    }

    @Override
    public double[] call() {
        return WorkerState.of(instance).remove(jobKey).cRows();
    }

    @Override
    public void setHazelcastInstance(HazelcastInstance hazelcastInstance) {
        this.instance = hazelcastInstance;
    }

    @Override
    public void writeData(ObjectDataOutput out) throws IOException {
        out.writeString(jobKey);
    }

    @Override
    public void readData(ObjectDataInput in) throws IOException {
        jobKey = in.readString();
    }

    @Override
    public int getFactoryId() {
        return MatmulSerialization.FACTORY_ID;
    }

    @Override
    public int getClassId() {
        return MatmulSerialization.COLLECT_BLOCK;
    }
}
