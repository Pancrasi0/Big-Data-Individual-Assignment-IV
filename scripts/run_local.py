#!/usr/bin/env python3
"""Experiment L: everything on ONE machine (local execution, several worker JVMs).

For every launch and matrix size it measures, each configuration in a fresh JVM (or fresh cluster):
  * the single-JVM baselines: basic i-j-k (Assignment 1), sequential i-k-j and parallel i-k-j with
    1..P threads (Assignment 3);
  * the distributed method with every layout W x T (W worker JVMs, T threads each): W x 1 for the
    strong-scaling series, and every split of the P physical cores (W * T = P).

The workers talk over the loopback interface, so this measures the framework and process overhead,
not a real network (see the report).

Usage:
  python3 scripts/run_local.py                 # full study (estimate: 30-45 min per launch on a 6-core PC)
  python3 scripts/run_local.py --quick         # 2-minute check that everything works
"""

import argparse
import sys
from pathlib import Path

import common

ENVIRONMENT = "local-1machine"
QUICK_OUT_DIR = "results_quick"
FULL_OUT_DIR = "results_local"
SINGLE_THREAD = 1
LAYOUT_SEPARATOR = "x"
CONFIGURATION_TIMEOUT_MINUTES = 60
CLUSTER_WAIT_SECONDS = 120


def parse_arguments():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--quick", action="store_true", help="tiny sizes, one launch: only checks the pipeline")
    parser.add_argument("--launches", type=int, default=3)
    parser.add_argument("--sizes", default="1000,2000,3000")
    parser.add_argument("--basic-sizes", default="1000,2000",
                        help="sizes for the basic i-j-k method (it is much slower)")
    parser.add_argument("--cores", type=int, default=common.physical_cores(),
                        help="physical cores to use (default: detected)")
    parser.add_argument("--warmup", type=int, default=2)
    parser.add_argument("--reps", type=int, default=5)
    parser.add_argument("--max-seconds", type=float, default=240)
    parser.add_argument("--worker-heap", default=common.DEFAULT_WORKER_HEAP)
    parser.add_argument("--out", default=None)
    return parser.parse_args()


def apply_quick_settings(args):
    args.launches = 1
    args.sizes = "200,400"
    args.basic_sizes = "200"
    args.warmup = 1
    args.reps = 3
    args.cores = min(args.cores, 2)


def layouts(cores):
    """W x 1 for every divisor W of the cores (strong scaling), plus every split W x T with W * T = cores."""
    worker_counts = common.divisors(cores)
    scaling = [(workers, SINGLE_THREAD) for workers in worker_counts]
    full_machine = [(workers, cores // workers) for workers in worker_counts]
    return sorted(set(scaling + full_machine), key=lambda layout: (layout[0] * layout[1], layout[0]))


def layout_label(workers, threads):
    return f"{workers}{LAYOUT_SEPARATOR}{threads}"


class LocalStudy:

    def __init__(self, args, out_dir):
        self.args = args
        self.out_dir = out_dir
        self.logs = out_dir / "logs"
        self.thread_counts = common.divisors(args.cores)
        self.layouts = layouts(args.cores)
        self.log = common.RunLog(out_dir / "run_local.log")
        self.failures = 0

    def run(self):
        self.logs.mkdir(parents=True, exist_ok=True)
        common.record_machine(self.out_dir)
        self.write_settings()
        self.log.write(f"Parallel thread counts {self.thread_counts}; distributed layouts W x T "
                       f"{[layout_label(*layout) for layout in self.layouts]}")
        for launch in range(1, self.args.launches + 1):
            for size in common.parse_int_list(self.args.sizes):
                self.run_baselines(launch, size)
                for workers, threads in self.layouts:
                    self.run_distributed(launch, size, workers, threads)
        self.log.write(f"Finished with {self.failures} failed run(s). "
                       f"Next: python3 scripts/analyze.py {self.out_dir}")
        return self.failures == 0

    def write_settings(self):
        lines = [f"{key} = {value}" for key, value in vars(self.args).items()]
        lines += [f"single_jvm_flags = {' '.join(common.SINGLE_JVM_FLAGS)}",
                  f"coordinator_flags = {' '.join(common.COORDINATOR_FLAGS)}",
                  f"worker_flags = {' '.join(common.worker_flags(self.args.worker_heap))}",
                  f"environment = {ENVIRONMENT}",
                  "order = for each launch, for each size: basic, sequential, parallel (ascending threads), "
                  "then distributed layouts (ascending total threads, then workers)"]
        (self.out_dir / "run_local_settings.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")

    def measurement_options(self, launch, size):
        return {"--sizes": size, "--warmup": self.args.warmup, "--reps": self.args.reps,
                "--max-seconds": self.args.max_seconds, "--out-dir": self.out_dir,
                "--environment": ENVIRONMENT, "--launch": launch}

    def run_baselines(self, launch, size):
        if size in common.parse_int_list(self.args.basic_sizes):
            self.run_single_jvm(launch, size, "basic", SINGLE_THREAD)
        self.run_single_jvm(launch, size, "sequential", SINGLE_THREAD)
        for threads in self.thread_counts:
            self.run_single_jvm(launch, size, "parallel", threads)

    def run_single_jvm(self, launch, size, variant, threads):
        options = self.measurement_options(launch, size) | {"--variants": variant, "--threads": threads}
        name = f"launch{launch}_n{size}_{variant}_t{threads}"
        self.log.write(f"launch {launch}  n={size}  {variant} ({threads} thread(s))")
        exit_code = common.run_java(common.java_command(common.SINGLE_JVM_FLAGS, "local", options),
                                    self.logs / f"{name}.log", CONFIGURATION_TIMEOUT_MINUTES * common.SECONDS_PER_MINUTE)
        self.check(exit_code, name)

    def run_distributed(self, launch, size, workers, threads):
        name = f"launch{launch}_n{size}_distributed_{layout_label(workers, threads)}"
        cluster_name = f"a4-{name}"
        self.log.write(f"launch {launch}  n={size}  distributed {workers} worker(s) x {threads} thread(s)")
        worker_command = common.java_command(common.worker_flags(self.args.worker_heap), "worker",
                                             {"--cluster-name": cluster_name, "--members": "127.0.0.1",
                                              "--bind": "127.0.0.1"})
        processes = [common.start_java(worker_command, self.logs / f"{name}_worker{index + 1}.log")
                     for index in range(workers)]
        try:
            options = self.measurement_options(launch, size) | {
                "--cluster-name": cluster_name, "--members": "127.0.0.1", "--workers": workers,
                "--worker-threads": threads, "--cluster-wait-seconds": CLUSTER_WAIT_SECONDS}
            exit_code = common.run_java(common.java_command(common.COORDINATOR_FLAGS, "coordinator", options),
                                        self.logs / f"{name}_coordinator.log",
                                        CONFIGURATION_TIMEOUT_MINUTES * common.SECONDS_PER_MINUTE)
            self.check(exit_code, name)
        finally:
            common.stop_processes(processes)

    def check(self, exit_code, name):
        if exit_code != 0:
            self.failures += 1
            self.log.write(f"  FAILED ({'timeout' if exit_code is None else 'exit ' + str(exit_code)}): "
                           f"see logs/{name}*.log")


def main():
    args = parse_arguments()
    if args.quick:
        apply_quick_settings(args)
    out_dir = Path(args.out or (QUICK_OUT_DIR if args.quick else FULL_OUT_DIR)).resolve()
    common.require_build()
    common.refuse_existing_results(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    return 0 if LocalStudy(args, out_dir).run() else 1


if __name__ == "__main__":
    sys.exit(main())
