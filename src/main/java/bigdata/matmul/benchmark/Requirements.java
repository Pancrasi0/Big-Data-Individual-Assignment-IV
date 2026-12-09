package bigdata.matmul.benchmark;

/** Argument checks that report a readable message to the command line. */
public final class Requirements {

    private Requirements() {
    }

    public static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
