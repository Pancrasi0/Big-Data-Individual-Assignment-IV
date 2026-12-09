package bigdata.matmul.cli;

/** The help text. */
public final class Usage {

    private Usage() {
    }

    public static String text() {
        return """
                Assignment 4 - Distributed matrix multiplication with Hazelcast

                Usage: java -cp "out:lib/*" bigdata.matmul.Main <mode> [--option value]...

                Modes
                  test           self-tests of the kernels, row blocks and verification (no network)
                  test-cluster   starts 3 workers inside this JVM and validates the distributed result
                  local          single-JVM baselines: basic (Assignment 1), sequential and parallel (Assignment 3)
                  worker         starts one worker (a Hazelcast member) and waits for the coordinator
                  coordinator    connects to the workers as a client and measures the distributed method
                  help           this text

                Measurement options (local, coordinator)
                  --sizes 500,1000          matrix sizes n (n x n)
                  --warmup 2 --reps 5       warm-up runs (excluded) and measured repetitions
                  --seed 42                 seed of A (B uses seed+1)
                  --max-seconds 240         time budget of one multiplication
                  --mem-budget-mb 3072      memory budget of the matrices held by this JVM
                  --out-dir results         where raw_measurements.csv and environment.txt go
                  --environment LABEL       label stored in every row (e.g. local-1machine)
                  --launch 1                launch number stored in every row

                local only
                  --variants basic,sequential,parallel
                  --threads 1,2,4           thread counts of the parallel method

                Cluster options (worker, coordinator)
                  --cluster-name matmul-a4  workers and coordinator must use the same name
                  --members 127.0.0.1       worker addresses (host or host:port), comma-separated; the
                                            coordinator gives the first blocks to the first listed workers
                  --port 5701               first port a worker tries (the next free one is used)
                  --bind IP                 worker only: network interface to use (recommended on a LAN)

                coordinator only
                  --workers 1,2,3           worker counts to measure (uses the first W workers)
                  --worker-threads 1        threads each worker uses for its block
                  --cluster-wait-seconds 120
                """;
    }
}
