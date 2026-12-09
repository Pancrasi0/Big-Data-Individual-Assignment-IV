package bigdata.matmul.distributed;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Keeps Hazelcast's console output to warnings, so that progress messages stay readable. */
public final class HazelcastLogging {

    private static final String HAZELCAST_LOGGER = "com.hazelcast";
    private static final Logger HAZELCAST = Logger.getLogger(HAZELCAST_LOGGER);

    private HazelcastLogging() {
    }

    public static void showWarningsOnly() {
        HAZELCAST.setLevel(Level.WARNING);
    }

    /** Members that leave one after another warn about each other; that is expected when a test cluster stops. */
    public static void showErrorsOnly() {
        HAZELCAST.setLevel(Level.SEVERE);
    }
}
