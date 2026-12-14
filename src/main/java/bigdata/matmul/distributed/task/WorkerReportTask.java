package bigdata.matmul.distributed.task;

import bigdata.matmul.benchmark.MemoryProbe;
import bigdata.matmul.benchmark.SystemInfo;
import bigdata.matmul.benchmark.ThreadProbe;
import com.hazelcast.nio.ObjectDataInput;
import com.hazelcast.nio.ObjectDataOutput;
import com.hazelcast.nio.serialization.IdentifiedDataSerializable;
import java.lang.management.ManagementFactory;
import java.util.concurrent.Callable;

/** Asks a worker to describe its machine and to measure its memory (after a garbage collection). */
public final class WorkerReportTask implements Callable<WorkerReport>, IdentifiedDataSerializable {

    private static final String SPACE = " ";

    @Override
    public WorkerReport call() {
        return new WorkerReport(describeMachine(new SystemInfo()), measureMemory(new MemoryProbe(), new ThreadProbe()));
    }

    private static WorkerReport.Machine describeMachine(SystemInfo info) {
        return new WorkerReport.Machine(
                info.hostName(),
                info.cpuModel(),
                info.physicalCoresPerSocket(),
                Runtime.getRuntime().availableProcessors(),
                info.totalRamBytes(),
                System.getProperty("os.name") + SPACE + System.getProperty("os.version") + SPACE
                        + System.getProperty("os.arch"),
                System.getProperty("java.vm.name") + SPACE + System.getProperty("java.version"),
                String.join(SPACE, ManagementFactory.getRuntimeMXBean().getInputArguments()),
                info.scalingGovernor());
    }

    private static WorkerReport.Memory measureMemory(MemoryProbe probe, ThreadProbe threads) {
        final long heapAfterGc = probe.liveHeapBytesAfterGc();
        return new WorkerReport.Memory(Runtime.getRuntime().maxMemory(), heapAfterGc,
                probe.currentResidentKilobytes(), probe.peakResidentKilobytes(), threads.liveThreads(),
                threads.peakThreads());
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
        return MatmulSerialization.WORKER_REPORT_TASK;
    }
}
