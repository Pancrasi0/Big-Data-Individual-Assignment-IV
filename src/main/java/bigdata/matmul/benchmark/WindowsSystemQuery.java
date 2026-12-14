package bigdata.matmul.benchmark;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * On Windows there is no {@code /proc} or {@code /sys}: the CPU model, the physical cores and the active power plan
 * are asked to PowerShell and {@code powercfg} instead. Any failure gives an empty answer, never an invented one.
 */
final class WindowsSystemQuery {

    private static final String OS_NAME_PROPERTY = "os.name";
    private static final String WINDOWS_PREFIX = "windows";
    private static final long TIMEOUT_SECONDS = 15L;
    private static final int SUCCESS = 0;
    private static final String[] CPU_MODEL_COMMAND = powerShell(
            "(Get-CimInstance Win32_Processor | Select-Object -First 1).Name");
    private static final String[] PHYSICAL_CORES_COMMAND = powerShell(
            "(Get-CimInstance Win32_Processor | Measure-Object -Property NumberOfCores -Sum).Sum");
    private static final String[] POWER_PLAN_COMMAND = {"powercfg", "/getactivescheme"};

    private WindowsSystemQuery() {
    }

    static boolean isWindows() {
        return System.getProperty(OS_NAME_PROPERTY, "").toLowerCase(Locale.ROOT).startsWith(WINDOWS_PREFIX);
    }

    static Optional<String> cpuModel() {
        return run(CPU_MODEL_COMMAND);
    }

    static Optional<String> physicalCores() {
        return run(PHYSICAL_CORES_COMMAND);
    }

    static Optional<String> powerPlan() {
        return run(POWER_PLAN_COMMAND);
    }

    private static String[] powerShell(String script) {
        return new String[] {"powershell", "-NoProfile", "-NonInteractive", "-Command", script};
    }

    private static Optional<String> run(String[] command) {
        if (!isWindows()) {
            return Optional.empty();
        }
        try {
            final Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            final String output = readAll(process.getInputStream()).trim();
            final boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return finished && process.exitValue() == SUCCESS && !output.isEmpty()
                    ? Optional.of(output) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
}
