package bigdata.matmul.benchmark;

/**
 * Network byte counters at one instant, or the difference between two instants. On the loopback interface every
 * byte is both sent and received, so a single number is kept for it.
 */
public record NetworkSnapshot(long loopbackBytes, long externalReceivedBytes, long externalTransmittedBytes) {

    private static final long ABSENT = -1L;

    public static final NetworkSnapshot UNAVAILABLE = new NetworkSnapshot(ABSENT, ABSENT, ABSENT);

    public boolean isAvailable() {
        return loopbackBytes != ABSENT;
    }

    public NetworkSnapshot since(NetworkSnapshot earlier) {
        if (!isAvailable() || !earlier.isAvailable()) {
            return UNAVAILABLE;
        }
        return new NetworkSnapshot(loopbackBytes - earlier.loopbackBytes,
                externalReceivedBytes - earlier.externalReceivedBytes,
                externalTransmittedBytes - earlier.externalTransmittedBytes);
    }
}
