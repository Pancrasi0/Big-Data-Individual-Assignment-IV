package bigdata.matmul.kernel;

public final class SequentialMultiplier implements MatrixMultiplier {

    private static final int FIRST_ROW = 0;

    @Override
    public void multiplyRows(double[] aRows, double[] b, double[] cRows, int rowCount, int size) {
        IkjRowKernel.multiplyRows(aRows, b, cRows, size, new RowRange(FIRST_ROW, rowCount));
    }
}
