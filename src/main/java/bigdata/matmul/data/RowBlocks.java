package bigdata.matmul.data;

import bigdata.matmul.kernel.RowRange;

/** Copies contiguous row blocks out of, and back into, flat row-major n x n matrices. */
public final class RowBlocks {

    private static final int FIRST_INDEX = 0;

    private RowBlocks() {
    }

    public static double[] copyRows(double[] matrix, RowRange rows, int size) {
        final double[] block = new double[rows.length() * size];
        System.arraycopy(matrix, firstIndexOf(rows, size), block, FIRST_INDEX, block.length);
        return block;
    }

    public static void placeRows(double[] matrix, double[] block, RowRange rows, int size) {
        if (block.length != rows.length() * size) {
            throw new IllegalArgumentException("Block of " + block.length + " values does not fit rows " + rows);
        }
        System.arraycopy(block, FIRST_INDEX, matrix, firstIndexOf(rows, size), block.length);
    }

    private static int firstIndexOf(RowRange rows, int size) {
        return rows.start() * size;
    }
}
