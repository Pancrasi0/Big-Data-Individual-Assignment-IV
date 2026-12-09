package bigdata.matmul.cli;

import java.util.HashMap;
import java.util.Map;

/** Reads {@code <mode> [--option value]...}. */
public final class CommandLineParser {

    private static final int MODE_INDEX = 0;
    private static final int FIRST_OPTION_INDEX = 1;
    private static final int OPTION_TOKEN_COUNT = 2;
    private static final int VALUE_OFFSET = 1;

    private CommandLineParser() {
    }

    public static CommandLine parse(String[] args) {
        if (args.length == 0) {
            return new CommandLine(Mode.HELP, Map.of());
        }
        final Mode mode = Mode.fromText(args[MODE_INDEX]);
        return new CommandLine(mode, readOptions(mode, args));
    }

    private static Map<String, String> readOptions(Mode mode, String[] args) {
        final Map<String, String> options = new HashMap<>();
        for (int index = FIRST_OPTION_INDEX; index < args.length; index += OPTION_TOKEN_COUNT) {
            final String key = args[index];
            if (!mode.accepts(key)) {
                throw new IllegalArgumentException("Option " + key + " is not accepted by this mode");
            }
            if (index + VALUE_OFFSET >= args.length) {
                throw new IllegalArgumentException("Missing value for " + key);
            }
            options.put(key, args[index + VALUE_OFFSET]);
        }
        return options;
    }
}
