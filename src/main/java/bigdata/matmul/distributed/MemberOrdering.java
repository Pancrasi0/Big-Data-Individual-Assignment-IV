package bigdata.matmul.distributed;

import com.hazelcast.cluster.Member;
import java.util.Comparator;
import java.util.List;

/**
 * Orders the workers as the user listed them in {@code --members}: the first workers listed receive the first
 * blocks, and a run with W workers uses the first W. An entry {@code host:port} matches one worker; an entry
 * {@code host} matches every worker on that host, ordered by port. Unlisted workers come last.
 */
final class MemberOrdering {

    private static final String HOST_PORT_SEPARATOR = ":";

    private final List<String> listedAddresses;

    MemberOrdering(List<String> listedAddresses) {
        this.listedAddresses = List.copyOf(listedAddresses);
    }

    List<Member> order(List<Member> members) {
        return members.stream()
                .sorted(Comparator.comparingInt(this::listPosition)
                        .thenComparing(member -> member.getAddress().getHost())
                        .thenComparingInt(member -> member.getAddress().getPort()))
                .toList();
    }

    private int listPosition(Member member) {
        final String host = member.getAddress().getHost();
        final String hostAndPort = host + HOST_PORT_SEPARATOR + member.getAddress().getPort();
        for (int position = 0; position < listedAddresses.size(); position++) {
            final String listed = listedAddresses.get(position);
            if (listed.equals(hostAndPort) || listed.equals(host)) {
                return position;
            }
        }
        return listedAddresses.size();
    }
}
