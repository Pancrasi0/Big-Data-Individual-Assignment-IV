package bigdata.matmul.kernel;

/**
 * Multiplies a block of rows of A by the whole of B.
 *
 * <p>All arrays are flat and row-major. {@code aRows} and {@code cRows} hold {@code rowCount} rows of
 * {@code size} columns; {@code b} is the full {@code size x size} matrix. Multiplying a whole square matrix is
 * the special case {@code rowCount == size}.
 */
public interface MatrixMultiplier extends AutoCloseable {

    void multiplyRows(double[] aRows, double[] b, double[] cRows, int rowCount, int size);

    default void multiply(double[] a, double[] b, double[] c, int size) {
        multiplyRows(a, b, c, size, size);
    }

    @Override
    default void close() {
    }
}
