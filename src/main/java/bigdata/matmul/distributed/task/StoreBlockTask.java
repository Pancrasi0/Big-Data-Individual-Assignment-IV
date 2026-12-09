package bigdata.matmul.distributed.task;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.HazelcastInstanceAware;
import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.io.IOException;
import java.util.concurrent.Callable;

/** Distribution phase: carries one row block of A and the whole of B to a worker, which keeps them. */
public final class StoreBlockTask implements Callable<Boolean>, IdentifiedDataSerializable, HazelcastInstanceAware {

    private String jobKey;
    private int rowCount;
    private int size;
    private double[] aRows;
    private double[] b;
    private transient HazelcastInstance instance;

    public StoreBlockTask() {
    }

    public StoreBlockTask(String jobKey, int rowCount, int size, double[] aRows, double[] b) {
        this.jobKey = jobKey;
        this.rowCount = rowCount;
        this.size = size;
        this.aRows = aRows;
        this.b = b;
    }

    @Override
    public Boolean call() {
        WorkerState.of(instance).store(jobKey, new WorkerJob(aRows, b, rowCount, size));
        return Boolean.TRUE;
    }

    @Override
    public void setHazelcastInstance(HazelcastInstance hazelcastInstance) {
        this.instance = hazelcastInstance;
    }

    @Override
    public void writeData(ObjectDataOutput out) throws IOException {
        out.writeString(jobKey);
        out.writeInt(rowCount);
        out.writeInt(size);
        out.writeDoubleArray(aRows);
        out.writeDoubleArray(b);
    }

    @Override
    public void readData(ObjectDataInput in) throws IOException {
        jobKey = in.readString();
        rowCount = in.readInt();
        size = in.readInt();
        aRows = in.readDoubleArray();
        b = in.readDoubleArray();
    }

    @Override
    public int getFactoryId() {
        return MatmulSerialization.FACTORY_ID;
    }

    @Override
    public int getClassId() {
        return MatmulSerialization.STORE_BLOCK;
    }
}
