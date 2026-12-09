package bigdata.matmul.benchmark;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Byte counters of this machine's network interfaces, from {@code /proc/net/dev} (Linux only). They count all
 * traffic of the machine, not only this program's, and include protocol overhead. Loopback traffic (between
 * processes on the same machine) is kept apart from traffic on the real interfaces.
 */
public final class NetworkCounters {

    private static final Path NETWORK_DEVICES = Path.of("/proc/net/dev");
    private static final String LOOPBACK_INTERFACE = "lo";
    private static final char NAME_SEPARATOR = ':';
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final int RECEIVED_BYTES_FIELD = 0;
    private static final int TRANSMITTED_BYTES_FIELD = 8;
    private static final int HEADER_LINES = 2;
    private static final int LINE_START = 0;
    private static final long NO_BYTES = 0L;

    public NetworkSnapshot read() {
        try {
            final List<String> lines = Files.readAllLines(NETWORK_DEVICES);
            long loopback = NO_BYTES;
            long externalReceived = NO_BYTES;
            long externalTransmitted = NO_BYTES;
            for (String line : lines.subList(HEADER_LINES, lines.size())) {
                final String name = line.substring(LINE_START, line.indexOf(NAME_SEPARATOR)).trim();
                final String[] fields = WHITESPACE.split(line.substring(line.indexOf(NAME_SEPARATOR) + 1).trim());
                final long received = Long.parseLong(fields[RECEIVED_BYTES_FIELD]);
                final long transmitted = Long.parseLong(fields[TRANSMITTED_BYTES_FIELD]);
                if (isLoopback(name)) {
                    loopback += received;
                } else {
                    externalReceived += received;
                    externalTransmitted += transmitted;
                }
            }
            return new NetworkSnapshot(loopback, externalReceived, externalTransmitted);
        } catch (IOException | RuntimeException e) {
            return NetworkSnapshot.UNAVAILABLE;
        }
    }

    private static boolean isLoopback(String interfaceName) {
        return LOOPBACK_INTERFACE.equals(interfaceName);
    }
}
