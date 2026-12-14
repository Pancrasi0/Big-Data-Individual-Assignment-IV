package bigdata.matmul.distributed.task;

import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.io.IOException;

/** What a worker reports about itself: its machine, its JVM and its memory use at the time of the report. */
public final class WorkerReport implements IdentifiedDataSerializable {

    private String hostName;
    private String cpuModel;
    private String physicalCoresPerSocket;
    private int logicalProcessors;
    private String totalRamBytes;
    private String operatingSystem;
    private String javaVersion;
    private String jvmArguments;
    private String scalingGovernor;
    private long maxHeapBytes;
    private long heapUsedAfterGcBytes;
    private long residentKilobytes;
    private long peakResidentKilobytes;
    private int liveThreads;
    private int peakThreads;

    public WorkerReport() {
    }

    WorkerReport(Machine machine, Memory memory) {
        this.hostName = machine.hostName();
        this.cpuModel = machine.cpuModel();
        this.physicalCoresPerSocket = machine.physicalCoresPerSocket();
        this.logicalProcessors = machine.logicalProcessors();
        this.totalRamBytes = machine.totalRamBytes();
        this.operatingSystem = machine.operatingSystem();
        this.javaVersion = machine.javaVersion();
        this.jvmArguments = machine.jvmArguments();
        this.scalingGovernor = machine.scalingGovernor();
        this.maxHeapBytes = memory.maxHeapBytes();
        this.heapUsedAfterGcBytes = memory.heapUsedAfterGcBytes();
        this.residentKilobytes = memory.residentKilobytes();
        this.peakResidentKilobytes = memory.peakResidentKilobytes();
        this.liveThreads = memory.liveThreads();
        this.peakThreads = memory.peakThreads();
    }

    record Machine(String hostName, String cpuModel, String physicalCoresPerSocket, int logicalProcessors,
            String totalRamBytes, String operatingSystem, String javaVersion, String jvmArguments,
            String scalingGovernor) {
    }

    record Memory(long maxHeapBytes, long heapUsedAfterGcBytes, long residentKilobytes, long peakResidentKilobytes,
            int liveThreads, int peakThreads) {
    }

    public String hostName() {
        return hostName;
    }

    public long heapUsedAfterGcBytes() {
        return heapUsedAfterGcBytes;
    }

    public long residentKilobytes() {
        return residentKilobytes;
    }

    public long peakResidentKilobytes() {
        return peakResidentKilobytes;
    }

    public int liveThreads() {
        return liveThreads;
    }

    public int peakThreads() {
        return peakThreads;
    }

    public String describeMachine() {
        return String.join("; ",
                "host=" + hostName,
                "cpu_model=" + cpuModel,
                "physical_cores_per_socket=" + physicalCoresPerSocket,
                "logical_processors=" + logicalProcessors,
                "total_ram_bytes=" + totalRamBytes,
                "os=" + operatingSystem,
                "java=" + javaVersion,
                "jvm_args=" + jvmArguments,
                "max_heap_bytes=" + maxHeapBytes,
                "cpu_scaling_governor=" + scalingGovernor);
    }

    @Override
    public void writeData(ObjectDataOutput out) throws IOException {
        out.writeString(hostName);
        out.writeString(cpuModel);
        out.writeString(physicalCoresPerSocket);
        out.writeInt(logicalProcessors);
        out.writeString(totalRamBytes);
        out.writeString(operatingSystem);
        out.writeString(javaVersion);
        out.writeString(jvmArguments);
        out.writeString(scalingGovernor);
        out.writeLong(maxHeapBytes);
        out.writeLong(heapUsedAfterGcBytes);
        out.writeLong(residentKilobytes);
        out.writeLong(peakResidentKilobytes);
        out.writeInt(liveThreads);
        out.writeInt(peakThreads);
    }

    @Override
    public void readData(ObjectDataInput in) throws IOException {
        hostName = in.readString();
        cpuModel = in.readString();
        physicalCoresPerSocket = in.readString();
        logicalProcessors = in.readInt();
        totalRamBytes = in.readString();
        operatingSystem = in.readString();
        javaVersion = in.readString();
        jvmArguments = in.readString();
        scalingGovernor = in.readString();
        maxHeapBytes = in.readLong();
        heapUsedAfterGcBytes = in.readLong();
        residentKilobytes = in.readLong();
        peakResidentKilobytes = in.readLong();
        liveThreads = in.readInt();
        peakThreads = in.readInt();
    }

    @Override
    public int getFactoryId() {
        return MatmulSerialization.FACTORY_ID;
    }

    @Override
    public int getClassId() {
        return MatmulSerialization.WORKER_REPORT;
    }
}
