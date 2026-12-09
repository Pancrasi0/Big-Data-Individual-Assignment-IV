package bigdata.matmul.cli;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** The parsed command line: a mode and its options, read with typed getters and defaults. */
public record CommandLine(Mode mode, Map<String, String> options) {

    private static final String LIST_SEPARATOR = ",";

    public CommandLine {
        options = Map.copyOf(options);
    }

    public List<Integer> integers(String option, List<Integer> defaultValue) {
        return list(option, Integer::parseInt, defaultValue);
    }

    public List<String> strings(String option, List<String> defaultValue) {
        return list(option, String::trim, defaultValue);
    }

    public int integer(String option, int defaultValue) {
        return value(option, Integer::parseInt, defaultValue);
    }

    public long longValue(String option, long defaultValue) {
        return value(option, Long::parseLong, defaultValue);
    }

    public double decimal(String option, double defaultValue) {
        return value(option, Double::parseDouble, defaultValue);
    }

    public String text(String option, String defaultValue) {
        return value(option, String::trim, defaultValue);
    }

    public Path path(String option, Path defaultValue) {
        return value(option, Path::of, defaultValue);
    }

    public Optional<String> optionalText(String option) {
        return Optional.ofNullable(options.get(option)).map(String::trim);
    }

    private <T> T value(String option, Function<String, T> parser, T defaultValue) {
        final String raw = options.get(option);
        if (raw == null) {
            return defaultValue;
        }
        try {
            return parser.apply(raw);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid value for " + option + ": " + raw);
        }
    }

    private <T> List<T> list(String option, Function<String, T> parser, List<T> defaultValue) {
        final String raw = options.get(option);
        if (raw == null) {
            return defaultValue;
        }
        try {
            return Arrays.stream(raw.split(LIST_SEPARATOR)).map(String::trim).map(parser).toList();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid list for " + option + ": " + raw);
        }
    }
}
