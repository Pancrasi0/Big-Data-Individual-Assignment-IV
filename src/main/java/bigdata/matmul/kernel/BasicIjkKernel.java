package bigdata.matmul.kernel;

/**
 * The basic triple loop of Assignment 1 (i-j-k order, one dot product per element of C), on the flat row-major
 * {@code double[]} layout used by every other method of this assignment.
 */
public final class BasicIjkKernel {

    private static final double ZERO = 0.0;

    private BasicIjkKernel() {
    }

    public static void multiplyRows(double[] a, double[] b, double[] c, int size, RowRange rows) {
        for (int i = rows.start(); i < rows.endExclusive(); i++) {
            final int rowOffset = i * size;
            for (int j = 0; j < size; j++) {
                c[rowOffset + j] = dotProductOfRowAndColumn(a, b, rowOffset, j, size);
            }
        }
    }

    private static double dotProductOfRowAndColumn(double[] a, double[] b, int rowOffset, int column, int size) {
        double sum = ZERO;
        for (int k = 0; k < size; k++) {
            sum += a[rowOffset + k] * b[k * size + column];
        }
        return sum;
    }
}
