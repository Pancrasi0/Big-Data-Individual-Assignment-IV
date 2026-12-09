package bigdata.matmul.validation;

import bigdata.matmul.data.MatrixGenerator;
import bigdata.matmul.distributed.DistributedMultiplier;
import bigdata.matmul.kernel.MatrixMultiplier;
import bigdata.matmul.kernel.SequentialMultiplier;
import java.io.PrintStream;
import java.util.Arrays;

/**
 * Checks the distributed multiplication on the real cluster before it is measured: identity and zero matrices,
 * and random matrices that must be bit-identical to the sequential kernel (every element of C is accumulated in
 * the same order on a worker as in the sequential run). Sizes include fewer rows than workers.
 */
public final class ClusterValidation {

    private static final int[] MATRIX_SIZES = {1, 2, 7, 64, 130};
    private static final long SEED_MULTIPLIER = 13L;
    private static final long SECOND_SEED_OFFSET = 1L;
    private static final double SENTINEL = 123.456;

    private final PrintStream out;
    private int totalChecks;
    private int failedChecks;

    public ClusterValidation(PrintStream out) {
        this.out = out;
    }

    public boolean run(DistributedMultiplier multiplier, String label) {
        totalChecks = 0;
        failedChecks = 0;
        for (int size : MATRIX_SIZES) {
            checkIdentityAndZero(multiplier, size);
            checkBitIdenticalToSequential(multiplier, size);
        }
        out.printf("Cluster validation %s: %d/%d passed.%n", label, totalChecks - failedChecks, totalChecks);
        return failedChecks == 0;
    }

    private void checkIdentityAndZero(DistributedMultiplier multiplier, int size) {
        final double[] matrix = MatrixGenerator.random(size, SEED_MULTIPLIER * size);
        final double[] identity = MatrixGenerator.identity(size);
        final double[] zero = new double[size * size];
        check("A*I == A n=" + size, Tolerance.areClose(distributedProduct(multiplier, matrix, identity, size), matrix));
        check("A*0 == 0 n=" + size, Tolerance.areClose(distributedProduct(multiplier, matrix, zero, size), zero));
    }

    private void checkBitIdenticalToSequential(DistributedMultiplier multiplier, int size) {
        final double[] a = MatrixGenerator.random(size, SEED_MULTIPLIER * size);
        final double[] b = MatrixGenerator.random(size, SEED_MULTIPLIER * size + SECOND_SEED_OFFSET);
        final double[] distributed = distributedProduct(multiplier, a, b, size);
        check("random vs reference n=" + size,
                Tolerance.areClose(distributed, ReferenceMultiplier.multiply(a, b, size)));
        check("bit-identical to sequential n=" + size, Arrays.equals(distributed, sequentialProduct(a, b, size)));
    }

    private static double[] distributedProduct(DistributedMultiplier multiplier, double[] a, double[] b, int size) {
        final double[] c = new double[size * size];
        Arrays.fill(c, SENTINEL);
        multiplier.multiply(a, b, c, size);
        return c;
    }

    private static double[] sequentialProduct(double[] a, double[] b, int size) {
        final double[] c = new double[size * size];
        try (MatrixMultiplier sequential = new SequentialMultiplier()) {
            sequential.multiply(a, b, c, size);
        }
        return c;
    }

    private void check(String name, boolean passed) {
        totalChecks++;
        if (!passed) {
            failedChecks++;
            out.println("  FAIL: " + name);
        }
    }
}
