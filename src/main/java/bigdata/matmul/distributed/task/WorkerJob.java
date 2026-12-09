package bigdata.matmul.distributed.task;

/** The data a worker holds for one multiplication: its rows of A, the whole of B and its rows of C. */
final class WorkerJob {

    private final double[] aRows;
    private final double[] b;
    private final double[] cRows;
    private final int rowCount;
    private final int size;

    WorkerJob(double[] aRows, double[] b, int rowCount, int size) {
        this.aRows = aRows;
        this.b = b;
        this.cRows = new double[aRows.length];
        this.rowCount = rowCount;
        this.size = size;
    }

    double[] aRows() {
        return aRows;
    }

    double[] b() {
        return b;
    }

    double[] cRows() {
        return cRows;
    }

    int rowCount() {
        return rowCount;
    }

    int size() {
        return size;
    }
}
