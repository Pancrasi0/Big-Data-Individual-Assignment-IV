package bigdata.matmul.distributed.task;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.HazelcastInstanceAware;
import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.util.concurrent.Callable;

/** Frees every job a worker still holds (for example after an aborted run). Returns how many were freed. */
public final class ReleaseJobsTask implements Callable<Integer>, IdentifiedDataSerializable, HazelcastInstanceAware {

    private transient HazelcastInstance instance;

    @Override
    public Integer call() {
        return WorkerState.of(instance).releaseAllJobs();
    }

    @Override
    public void setHazelcastInstance(HazelcastInstance hazelcastInstance) {
        this.instance = hazelcastInstance;
    }

    @Override
    public void writeData(ObjectDataOutput out) {
    }

    @Override
    public void readData(ObjectDataInput in) {
    }

    @Override
    public int getFactoryId() {
        return MatmulSerialization.FACTORY_ID;
    }

    @Override
    public int getClassId() {
        return MatmulSerialization.RELEASE_JOBS;
    }
}
