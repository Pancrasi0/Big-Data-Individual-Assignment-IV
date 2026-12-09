package bigdata.matmul.distributed.task;

import com.hazelcast.nio.serialization.DataSerializableFactory;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;

/**
 * Creates the objects that travel between the coordinator and the workers. {@code IdentifiedDataSerializable}
 * writes the matrix blocks as raw {@code double} arrays, without Java serialization or reflection.
 */
public final class MatmulSerialization implements DataSerializableFactory {

    public static final int FACTORY_ID = 4004;

    static final int STORE_BLOCK = 1;
    static final int COMPUTE_BLOCK = 2;
    static final int COLLECT_BLOCK = 3;
    static final int RELEASE_JOBS = 4;
    static final int WORKER_REPORT_TASK = 5;
    static final int WORKER_REPORT = 6;

    @Override
    public IdentifiedDataSerializable create(int classId) {
        return switch (classId) {
            case STORE_BLOCK -> new StoreBlockTask();
            case COMPUTE_BLOCK -> new ComputeBlockTask();
            case COLLECT_BLOCK -> new CollectBlockTask();
            case RELEASE_JOBS -> new ReleaseJobsTask();
            case WORKER_REPORT_TASK -> new WorkerReportTask();
            case WORKER_REPORT -> new WorkerReport();
            default -> throw new IllegalArgumentException("Unknown class id " + classId);
        };
    }
}
