package bigdata.matmul.cli;

import java.util.Locale;
import java.util.Set;

/** What the program does, with the options each mode accepts. */
public enum Mode {
    HELP("help", Set.of()),
    TEST("test", Set.of()),
    TEST_CLUSTER("test-cluster", Set.of()),
    LOCAL("local", Options.LOCAL),
    WORKER("worker", Options.CLUSTER),
    COORDINATOR("coordinator", Options.COORDINATOR);

    private final String text;
    private final Set<String> acceptedOptions;

    Mode(String text, Set<String> acceptedOptions) {
        this.text = text;
        this.acceptedOptions = acceptedOptions;
    }

    public boolean accepts(String option) {
        return acceptedOptions.contains(option);
    }

    public static Mode fromText(String text) {
        final String normalised = text.toLowerCase(Locale.ROOT);
        for (Mode mode : values()) {
            if (mode.text.equals(normalised)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown mode: " + text);
    }
}
