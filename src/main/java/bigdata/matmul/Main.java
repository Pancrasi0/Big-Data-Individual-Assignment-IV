package bigdata.matmul;

import bigdata.matmul.benchmark.DistributedBenchmark;
import bigdata.matmul.benchmark.LocalBenchmark;
import bigdata.matmul.cli.CommandLine;
import bigdata.matmul.cli.CommandLineParser;
import bigdata.matmul.cli.SettingsReader;
import bigdata.matmul.cli.Usage;
import bigdata.matmul.distributed.WorkerNode;
import bigdata.matmul.kernel.MultiplierFactory;
import bigdata.matmul.validation.InProcessClusterTest;
import bigdata.matmul.validation.SelfTest;
import java.io.IOException;

public final class Main {

    private static final int EXIT_OK = 0;
    private static final int EXIT_FAILURE = 1;
    private static final int EXIT_USAGE = 2;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    private static int run(String[] args) {
        final CommandLine commandLine;
        try {
            commandLine = CommandLineParser.parse(args);
            return dispatch(commandLine);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.print(Usage.text());
            return EXIT_USAGE;
        } catch (IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            return EXIT_FAILURE;
        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());
            return EXIT_FAILURE;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return EXIT_FAILURE;
        }
    }

    private static int dispatch(CommandLine commandLine) throws IOException, InterruptedException {
        return switch (commandLine.mode()) {
            case HELP -> {
                System.out.print(Usage.text());
                yield EXIT_OK;
            }
            case TEST -> exitCode(new SelfTest(System.out, new MultiplierFactory()).run());
            case TEST_CLUSTER -> exitCode(new InProcessClusterTest(System.out).run());
            case LOCAL -> exitCode(refuseOnFailedTests(
                    new LocalBenchmark(SettingsReader.local(commandLine), System.out).run()));
            case WORKER -> {
                new WorkerNode(SettingsReader.cluster(commandLine), System.out).runUntilStopped();
                yield EXIT_OK;
            }
            case COORDINATOR -> exitCode(refuseOnFailedTests(
                    new DistributedBenchmark(SettingsReader.coordinator(commandLine), System.out).run()));
        };
    }

    private static boolean refuseOnFailedTests(boolean measured) {
        if (!measured) {
            System.err.println("Validation failed: refusing to benchmark.");
        }
        return measured;
    }

    private static int exitCode(boolean success) {
        return success ? EXIT_OK : EXIT_FAILURE;
    }
}
