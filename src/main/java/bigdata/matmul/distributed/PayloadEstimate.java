package bigdata.matmul.distributed;

/**
 * Bytes of matrix data that one distributed multiplication moves, without serialization headers or network
 * protocol overhead. Every worker receives its rows of A and the whole of B, so B is sent once per worker.
 */
public final class PayloadEstimate {

    /** A worker holds two row blocks: its rows of A and its rows of C. */
    private static final int ROW_BLOCKS_PER_WORKER = 2;

    private PayloadEstimate() {
    }

    public static long sentBytes(int size, int workers) {
        final long matrixBytes = matrixBytes(size);
        return matrixBytes + (long) workers * matrixBytes;
    }

    public static long receivedBytes(int size) {
        return matrixBytes(size);
    }

    /** Data a worker holds while it computes: its rows of A and of C, and the whole of B. */
    public static long workerStorageBytes(int size, int rowCount) {
        final long blockBytes = (long) Double.BYTES * rowCount * size;
        return matrixBytes(size) + ROW_BLOCKS_PER_WORKER * blockBytes;
    }

    private static long matrixBytes(int size) {
        return (long) Double.BYTES * size * size;
    }
}
