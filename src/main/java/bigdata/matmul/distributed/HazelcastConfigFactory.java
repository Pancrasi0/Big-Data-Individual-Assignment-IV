package bigdata.matmul.distributed;

import bigdata.matmul.distributed.task.MatmulSerialization;
import com.hazelcast.client.config.ClientConfig;
import com.hazelcast.config.Config;
import com.hazelcast.config.JoinConfig;
import com.hazelcast.config.NetworkConfig;
import java.util.concurrent.TimeUnit;

/** Builds the Hazelcast configuration of a worker (cluster member) and of the coordinator (client). */
public final class HazelcastConfigFactory {

    public static final String EXECUTOR_NAME = "matmul";

    /** One block per worker is in flight at a time; a second thread lets a report task run next to it. */
    private static final int EXECUTOR_POOL_SIZE = 2;
    private static final String PHONE_HOME_PROPERTY = "hazelcast.phone.home.enabled";
    private static final String LOGGING_TYPE_PROPERTY = "hazelcast.logging.type";
    private static final String BIND_ANY_PROPERTY = "hazelcast.socket.bind.any";
    private static final String CLIENT_INVOCATION_TIMEOUT_PROPERTY = "hazelcast.client.invocation.timeout.seconds";
    private static final String JDK_LOGGING = "jdk";
    private static final String HOST_PORT_SEPARATOR = ":";
    private static final String DISABLED = "false";
    /** A single block multiplication can take minutes; the client must not give up on it. */
    private static final long CLIENT_INVOCATION_TIMEOUT_SECONDS = TimeUnit.HOURS.toSeconds(2);
    private static final long CLIENT_CONNECT_TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(2);

    private HazelcastConfigFactory() {
    }

    public static Config memberConfig(ClusterSettings settings) {
        final Config config = new Config();
        config.setClusterName(settings.clusterName());
        config.setProperty(PHONE_HOME_PROPERTY, DISABLED);
        config.setProperty(LOGGING_TYPE_PROPERTY, JDK_LOGGING);
        configureNetwork(config, settings);
        config.getExecutorConfig(EXECUTOR_NAME).setPoolSize(EXECUTOR_POOL_SIZE).setStatisticsEnabled(false);
        config.getSerializationConfig()
                .addDataSerializableFactory(MatmulSerialization.FACTORY_ID, new MatmulSerialization());
        return config;
    }

    public static ClientConfig clientConfig(ClusterSettings settings) {
        final ClientConfig config = new ClientConfig();
        config.setClusterName(settings.clusterName());
        config.setProperty(PHONE_HOME_PROPERTY, DISABLED);
        config.setProperty(LOGGING_TYPE_PROPERTY, JDK_LOGGING);
        config.setProperty(CLIENT_INVOCATION_TIMEOUT_PROPERTY, Long.toString(CLIENT_INVOCATION_TIMEOUT_SECONDS));
        config.getNetworkConfig().addAddress(clientAddresses(settings));
        config.getConnectionStrategyConfig().getConnectionRetryConfig()
                .setClusterConnectTimeoutMillis(CLIENT_CONNECT_TIMEOUT_MILLIS);
        config.getSerializationConfig()
                .addDataSerializableFactory(MatmulSerialization.FACTORY_ID, new MatmulSerialization());
        return config;
    }

    /** A listed host without a port is contacted at the first worker port; the client then finds every member. */
    private static String[] clientAddresses(ClusterSettings settings) {
        return settings.memberAddresses().stream()
                .map(address -> hasPort(address) ? address : address + HOST_PORT_SEPARATOR + settings.port())
                .toArray(String[]::new);
    }

    private static boolean hasPort(String address) {
        return address.contains(HOST_PORT_SEPARATOR);
    }

    private static void configureNetwork(Config config, ClusterSettings settings) {
        final NetworkConfig network = config.getNetworkConfig();
        network.setPort(settings.port()).setPortAutoIncrement(true);
        settings.bindAddress().ifPresent(address -> {
            network.getInterfaces().setEnabled(true).addInterface(address);
            config.setProperty(BIND_ANY_PROPERTY, DISABLED);
        });
        final JoinConfig join = network.getJoin();
        join.getMulticastConfig().setEnabled(false);
        join.getAutoDetectionConfig().setEnabled(false);
        join.getTcpIpConfig().setEnabled(true).setMembers(settings.memberAddresses());
    }
}
