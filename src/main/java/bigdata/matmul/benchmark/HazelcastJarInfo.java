package bigdata.matmul.benchmark;

import com.hazelcast.instance.BuildInfoProvider;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Version and SHA-256 of the Hazelcast library actually loaded, for the environment record. */
public final class HazelcastJarInfo {

    private static final String DIGEST_ALGORITHM = "SHA-256";
    private static final int BUFFER_BYTES = 1 << 16;
    private static final int END_OF_STREAM = -1;
    private static final int START = 0;

    private HazelcastJarInfo() {
    }

    public static String version() {
        return BuildInfoProvider.getBuildInfo().getVersion();
    }

    public static String location() {
        try {
            return jarPath().toString();
        } catch (URISyntaxException | RuntimeException e) {
            return SystemInfo.UNKNOWN;
        }
    }

    public static String sha256() {
        try (InputStream in = Files.newInputStream(jarPath())) {
            final MessageDigest digest = MessageDigest.getInstance(DIGEST_ALGORITHM);
            final byte[] buffer = new byte[BUFFER_BYTES];
            for (int read = in.read(buffer); read != END_OF_STREAM; read = in.read(buffer)) {
                digest.update(buffer, START, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | URISyntaxException | NoSuchAlgorithmException | RuntimeException e) {
            return SystemInfo.UNKNOWN;
        }
    }

    private static Path jarPath() throws URISyntaxException {
        return Path.of(BuildInfoProvider.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    }
}
