"""Shared helpers of the experiment scripts: JVM flags, starting and stopping Java processes, run logs."""

import datetime
import os
import platform
import signal
import subprocess
import sys
import time
from pathlib import Path

REPOSITORY = Path(__file__).resolve().parent.parent
CLASSPATH = f"{REPOSITORY / 'out'}{os.pathsep}{REPOSITORY / 'lib' / '*'}"
MAIN_CLASS = "bigdata.matmul.Main"
RESULTS_FILE = "raw_measurements.csv"

# Hazelcast asks for these to use its faster internal code paths (it prints a warning without them).
HAZELCAST_MODULE_FLAGS = [
    "--add-modules", "java.se",
    "--add-exports", "java.base/jdk.internal.ref=ALL-UNNAMED",
    "--add-opens", "java.base/java.lang=ALL-UNNAMED",
    "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED",
    "--add-opens", "java.management/sun.management=ALL-UNNAMED",
    "--add-opens", "jdk.management/com.sun.management.internal=ALL-UNNAMED",
]
GARBAGE_COLLECTOR = ["-XX:+UseParallelGC"]

# Same heap as the single-JVM runs of Assignment 3.
SINGLE_JVM_FLAGS = ["-Xms4g", "-Xmx4g"] + GARBAGE_COLLECTOR
# The coordinator holds A, B and C plus the serialized copies of B that are in flight.
COORDINATOR_FLAGS = ["-Xms3g", "-Xmx3g"] + GARBAGE_COLLECTOR + HAZELCAST_MODULE_FLAGS
# No -Xms for workers: up to 6 of them share one machine, so each heap only grows as far as it needs.
DEFAULT_WORKER_HEAP = "1536m"

WORKER_STOP_SECONDS = 30
SECONDS_PER_MINUTE = 60


def worker_flags(heap):
    return [f"-Xmx{heap}"] + GARBAGE_COLLECTOR + HAZELCAST_MODULE_FLAGS


def java_command(jvm_flags, mode, options):
    command = ["java", *jvm_flags, "-cp", CLASSPATH, MAIN_CLASS, mode]
    for key, value in options.items():
        command += [key, str(value)]
    return command


def comma_list(values):
    return ",".join(str(value) for value in values)


def parse_int_list(text):
    return [int(part) for part in text.split(",") if part.strip()]


class RunLog:
    """Progress lines with timestamps, printed and appended to a log file."""

    def __init__(self, path):
        self.path = path

    def write(self, message):
        line = f"[{datetime.datetime.now().strftime('%H:%M:%S')}] {message}"
        print(line, flush=True)
        with open(self.path, "a", encoding="utf-8") as log:
            log.write(line + "\n")


def run_java(command, log_file, timeout_seconds):
    """Runs one Java process to completion, its output going to log_file. Returns the exit code."""
    with open(log_file, "a", encoding="utf-8") as log:
        log.write("$ " + " ".join(command) + "\n")
        log.flush()
        try:
            return subprocess.run(command, stdout=log, stderr=subprocess.STDOUT, cwd=REPOSITORY,
                                  timeout=timeout_seconds).returncode
        except subprocess.TimeoutExpired:
            log.write(f"TIMEOUT after {timeout_seconds} s\n")
            return None


def start_java(command, log_file):
    log = open(log_file, "a", encoding="utf-8")
    log.write("$ " + " ".join(command) + "\n")
    log.flush()
    return subprocess.Popen(command, stdout=log, stderr=subprocess.STDOUT, cwd=REPOSITORY), log


def stop_processes(processes):
    """Asks every process to stop (SIGTERM runs the worker's shutdown hook) and waits for all of them."""
    for process, _ in processes:
        if process.poll() is None:
            process.send_signal(signal.SIGTERM)
    deadline = time.monotonic() + WORKER_STOP_SECONDS
    for process, log in processes:
        remaining = max(0.0, deadline - time.monotonic())
        try:
            process.wait(timeout=remaining)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()
        log.close()


def record_machine(out_dir):
    """Saves the CPU topology and the software versions next to the results."""
    commands = {
        "lscpu.txt": ["lscpu"],
        "lscpu_e.txt": ["lscpu", "-e"],
        "java_version.txt": ["java", "-version"],
        "git_commit.txt": ["git", "-C", str(REPOSITORY), "rev-parse", "HEAD"],
    }
    for file_name, command in commands.items():
        try:
            result = subprocess.run(command, capture_output=True, text=True, check=False)
            (out_dir / file_name).write_text(result.stdout + result.stderr, encoding="utf-8")
        except OSError as error:
            (out_dir / file_name).write_text(f"not available: {error}\n", encoding="utf-8")
    (out_dir / "python_platform.txt").write_text(
        f"python {sys.version}\nplatform {platform.platform()}\n", encoding="utf-8")


def physical_cores():
    """Physical cores of this machine (lscpu), or the logical processor count if lscpu is missing."""
    try:
        output = subprocess.run(["lscpu", "-p=core,socket"], capture_output=True, text=True, check=True).stdout
        cores = {line for line in output.splitlines() if line and not line.startswith("#")}
        return len(cores)
    except (OSError, subprocess.CalledProcessError):
        return os.cpu_count() or 1


def divisors(number):
    return [value for value in range(1, number + 1) if number % value == 0]


def refuse_existing_results(out_dir):
    if (out_dir / RESULTS_FILE).exists():
        sys.exit(f"{out_dir / RESULTS_FILE} already exists: move or delete {out_dir} first, "
                 f"so that results of different sessions are not mixed.")


def require_build():
    if not (REPOSITORY / "out" / "bigdata" / "matmul" / "Main.class").exists():
        sys.exit("Build first: bash scripts/build.sh")
