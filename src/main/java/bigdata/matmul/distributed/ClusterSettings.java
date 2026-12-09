package bigdata.matmul.distributed;

import java.util.List;
import java.util.Optional;

/**
 * How a worker or the coordinator finds the cluster.
 *
 * @param clusterName      Hazelcast cluster name; members and clients only join a cluster with the same name
 * @param memberAddresses  addresses of the workers ({@code host} or {@code host:port}), in the order in which the
 *                         coordinator assigns blocks to them
 * @param port             first port a worker tries; the next free port is used if it is taken
 * @param bindAddress      network interface a worker binds to (empty: Hazelcast chooses)
 */
public record ClusterSettings(String clusterName, List<String> memberAddresses, int port,
        Optional<String> bindAddress) {

    public static final String DEFAULT_CLUSTER_NAME = "matmul-a4";
    public static final List<String> DEFAULT_MEMBER_ADDRESSES = List.of("127.0.0.1");
    public static final int DEFAULT_PORT = 5701;

    private static final int MIN_PORT = 1;
    private static final int MAX_PORT = 65535;

    public ClusterSettings {
        memberAddresses = List.copyOf(memberAddresses);
        if (clusterName.isBlank()) {
            throw new IllegalArgumentException("the cluster name must not be empty");
        }
        if (memberAddresses.isEmpty()) {
            throw new IllegalArgumentException("at least one member address is required");
        }
        if (port < MIN_PORT || port > MAX_PORT) {
            throw new IllegalArgumentException("the port must be in [" + MIN_PORT + ", " + MAX_PORT + "]");
        }
    }

    public static ClusterSettings defaults() {
        return new ClusterSettings(DEFAULT_CLUSTER_NAME, DEFAULT_MEMBER_ADDRESSES, DEFAULT_PORT, Optional.empty());
    }
}
