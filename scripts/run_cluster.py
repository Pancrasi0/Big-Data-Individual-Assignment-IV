#!/usr/bin/env python3
"""Experiment M: the distributed method on SEVERAL machines (one worker per machine).

Before running this, start one worker on every machine (including this one if it should compute):
    bash scripts/start_worker.sh --members IP1,IP2,IP3 --bind <IP of that machine>
List the machines in --members in the order in which they should be added: a run with W workers
uses the first W listed. Then, on the coordinator machine (normally IP1):

    python3 scripts/run_cluster.py --members IP1,IP2,IP3 --worker-threads 6

For every launch and size this measures, each in a fresh coordinator JVM:
  * on this machine, the single-JVM baselines: sequential, and parallel with --worker-threads threads;
  * the distributed method with W = 1..(number of members) workers, --worker-threads threads each.

The workers keep running between configurations, so their peak resident memory is a running maximum
(the heap after GC is measured per configuration).
"""

import argparse
import sys
from pathlib import Path

import common

DEFAULT_OUT_DIR = "results_cluster"
DEFAULT_CLUSTER_NAME = "matmul-a4"
SINGLE_THREAD = 1
CONFIGURATION_TIMEOUT_MINUTES = 60
CLUSTER_WAIT_SECONDS = 120
FIRST_LAUNCH = 1


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--members", required=True, help="worker IPs, comma-separated, in order of use")
    parser.add_argument("--worker-threads", type=int, required=True,
                        help="threads per worker (normally the physical cores of each machine)")
    parser.add_argument("--workers", default=None, help="worker counts (default: 1..number of members)")
    parser.add_argument("--cluster-name", default=DEFAULT_CLUSTER_NAME)
    parser.add_argument("--environment", default=None, help="label, default lan-<N>machines")
    parser.add_argument("--launches", type=int, default=3)
    parser.add_argument("--sizes", default="1000,2000,3000")
    parser.add_argument("--warmup", type=int, default=2)
    parser.add_argument("--reps", type=int, default=5)
    parser.add_argument("--max-seconds", type=float, default=240)
    parser.add_argument("--skip-baselines", action="store_true",
                        help="do not measure the single-JVM baselines on this machine")
    parser.add_argument("--out", default=DEFAULT_OUT_DIR)
    return parser.parse_args()


class ClusterStudy:

    def __init__(self, args, out_dir):
        self.args = args
        self.out_dir = out_dir
        self.logs = out_dir / "logs"
        self.members = [member.strip() for member in args.members.split(",") if member.strip()]
        self.worker_counts = (common.parse_int_list(args.workers) if args.workers
                              else list(range(1, len(self.members) + 1)))
        self.environment = args.environment or f"lan-{len(self.members)}machines"
        self.log = common.RunLog(out_dir / "run_cluster.log")
        self.failures = 0

    def run(self):
        self.logs.mkdir(parents=True, exist_ok=True)
        common.record_machine(self.out_dir)
        self.write_settings()
        for launch in range(FIRST_LAUNCH, self.args.launches + 1):
            for size in common.parse_int_list(self.args.sizes):
                if not self.args.skip_baselines:
                    self.run_single_jvm(launch, size, "sequential", SINGLE_THREAD)
                    self.run_single_jvm(launch, size, "parallel", self.args.worker_threads)
                for workers in self.worker_counts:
                    self.run_distributed(launch, size, workers)
        self.log.write(f"Finished with {self.failures} failed run(s). "
                       f"Next: python3 scripts/analyze.py {self.out_dir}")
        return self.failures == 0

    def write_settings(self):
        lines = [f"{key} = {value}" for key, value in vars(self.args).items()]
        lines += [f"single_jvm_flags = {' '.join(common.SINGLE_JVM_FLAGS)}",
                  f"coordinator_flags = {' '.join(common.COORDINATOR_FLAGS)}",
                  "worker_flags = see scripts/start_worker.sh (WORKER_HEAP)",
                  f"environment = {self.environment}",
                  f"worker_counts = {self.worker_counts}"]
        (self.out_dir / "run_cluster_settings.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")

    def measurement_options(self, launch, size):
        return {"--sizes": size, "--warmup": self.args.warmup, "--reps": self.args.reps,
                "--max-seconds": self.args.max_seconds, "--out-dir": self.out_dir,
                "--environment": self.environment, "--launch": launch}

    def run_single_jvm(self, launch, size, variant, threads):
        name = f"launch{launch}_n{size}_{variant}_t{threads}"
        self.log.write(f"launch {launch}  n={size}  {variant} ({threads} thread(s)) on this machine")
        options = self.measurement_options(launch, size) | {"--variants": variant, "--threads": threads}
        self.check(common.run_java(common.java_command(common.SINGLE_JVM_FLAGS, "local", options),
                                   self.logs / f"{name}.log",
                                   CONFIGURATION_TIMEOUT_MINUTES * common.SECONDS_PER_MINUTE), name)

    def run_distributed(self, launch, size, workers):
        name = f"launch{launch}_n{size}_distributed_{workers}x{self.args.worker_threads}"
        self.log.write(f"launch {launch}  n={size}  distributed {workers} worker(s) x "
                       f"{self.args.worker_threads} thread(s)")
        options = self.measurement_options(launch, size) | {
            "--cluster-name": self.args.cluster_name, "--members": common.comma_list(self.members),
            "--workers": workers, "--worker-threads": self.args.worker_threads,
            "--cluster-wait-seconds": CLUSTER_WAIT_SECONDS}
        self.check(common.run_java(common.java_command(common.COORDINATOR_FLAGS, "coordinator", options),
                                   self.logs / f"{name}.log",
                                   CONFIGURATION_TIMEOUT_MINUTES * common.SECONDS_PER_MINUTE), name)

    def check(self, exit_code, name):
        if exit_code != 0:
            self.failures += 1
            self.log.write(f"  FAILED ({'timeout' if exit_code is None else 'exit ' + str(exit_code)}): "
                           f"see logs/{name}.log")


def main():
    args = parse_arguments()
    out_dir = Path(args.out).resolve()
    common.require_build()
    common.refuse_existing_results(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    return 0 if ClusterStudy(args, out_dir).run() else 1


if __name__ == "__main__":
    sys.exit(main())
