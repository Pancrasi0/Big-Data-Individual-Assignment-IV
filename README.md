# Assignment 4 — Distributed Matrix Multiplication (Java + Hazelcast)

BIG DATA · Grado en Ciencia e Ingeniería de Datos · ULPGC · 2026-2027
Author: Pablo Martín Perdomo — Assignment 4

Java 21 with [Hazelcast](https://hazelcast.com/) 5.7.0 (Community Edition, Apache 2.0), plus Python scripts for the experiments, tables and plots. The report is in [`report/`](report/) (LaTeX source; the PDF is added once the experiments have been run).

## Research question

How does a row-block distributed matrix multiplication on Hazelcast scale with the number of workers, and how much of its end-to-end time is computation, data distribution, result collection and framework overhead — compared with the sequential and the shared-memory parallel versions on the same hardware?

Two experiments:

| Experiment | Where | What it can show | Script |
|---|---|---|---|
| **M** (multi-machine, main) | 2–3 PCs on one LAN, one worker per PC | real network transfer and multi-machine scaling | `scripts/start_worker.sh` + `scripts/run_cluster.py` |
| **L** (local, complementary) | one machine, several worker JVMs talking over loopback | framework, serialization and process overhead; worker count vs threads at equal cores | `scripts/run_local.py` |

Experiment M is the main experiment. Experiment L is a *local execution with multiple workers*, which the assignment admits only with the instructor's permission: it cannot show inter-machine network performance or multi-machine memory capacity, every result from it is labelled `local-1machine`, and it is reported only as a complement that separates framework overhead from network cost.

## How the distributed multiplication works

```
             coordinator (Hazelcast client; generates A and B, assembles C)
        ┌───────────────┬─────────────────────┬───────────────┐
        │ 1. distribute │  rows of A (block w) + the whole of B, to every worker w
        │ 2. compute    │  worker w: C_w = A_w · B   (i-k-j kernel of Assignment 3, T threads)
        │ 3. collect    │  worker w returns C_w; the coordinator copies it into C
        ▼               ▼                     ▼
     worker 1        worker 2      ...     worker W        (Hazelcast cluster members)
```

* **Partitioning:** the n rows of A are split into W contiguous blocks whose lengths differ by at most one row (the `RowPartitioner` of Assignment 3). Each worker computes exactly its rows of C; nothing is shared for writing.
* **Placement:** the coordinator sends each block to one chosen worker with `IExecutorService.submitToMember`; the worker keeps the data in its own memory (the Hazelcast user context) between the phases. Workers are used in the order they are listed in `--members`; a run with W workers uses the first W.
* **Phases and barriers:** the coordinator waits for every worker after each phase, so the three phases never overlap and add up to the end-to-end time. The worker also times its own kernel.
* **Serialization:** all messages are `IdentifiedDataSerializable`; matrix blocks are written as raw `double` arrays (no Java serialization).
* **Data volume per multiplication:** sent = 8·n²·(1 + W) bytes (A once, B once per worker), received = 8·n² bytes (C). B is the part that grows with W.
* **Same arithmetic:** every element of C is accumulated in the same order as in the sequential i-k-j kernel, so the distributed result is **bit-identical** to the sequential one for every W and T (checked before every benchmark).

## Methods compared

| Method | Description | Origin |
|---|---|---|
| `ijk_basic` | Basic triple loop, i-j-k order (dot product per element), flat row-major `double[]` | Assignment 1 algorithm |
| `ikj_sequential` | i-k-j loop order over flat row-major `double[]` | Assignment 3 baseline |
| `ikj_parallel` | Same kernel, rows split among p threads of a fixed pool (static scheduling) | Assignment 3 |
| `ikj_distributed` | Same kernel on W Hazelcast workers, T threads each (`W×T` layout) | this assignment |

All four use the same inputs, numeric type (`double`), storage layout and verification.

## Reuse from earlier assignments

* **Assignment 3** — [`-Big-Data-Individual-Assignment-III`](https://github.com/Pancrasi0/-Big-Data-Individual-Assignment-III), commit `8e944411c84faeefa0522ade966faadba1e195ef`: the i-k-j kernel (`IkjRowKernel`, unchanged), `RowRange`, `RowPartitioner`, the parallel method (adapted to multiply a block of rows; its threads are now daemon threads), the input generator, the tolerance, the Freivalds check, the reference multiplier, the self-tests (extended), the memory probe (extended with `VmRSS`), the CSV conventions and the statistics (median of launch medians).
* **Assignment 1** — [`BigDataIndividualAssignement`](https://github.com/Pancrasi0/BigDataIndividualAssignement), commit `1d14b2232cafc42517814cca0a8105ce806b86b1`: the basic i-j-k algorithm. In Assignment 1 it used `int[][]`; here it uses the flat `double[]` layout and inputs of the other methods, so that the comparison is controlled.

The earlier repositories were not modified.

## Repository layout

```
src/main/java/bigdata/matmul/
  Main.java
  kernel/        IkjRowKernel, BasicIjkKernel, MatrixMultiplier, Sequential/Parallel/BasicMultiplier,
                 RowPartitioner, RowRange, MultiplierFactory, MultiplierSpec, Variant
  data/          MatrixGenerator, RowBlocks
  distributed/   ClusterSettings, HazelcastConfigFactory, WorkerNode, ClusterConnection, MemberOrdering,
                 DistributedMultiplier, DistributedTimings, PayloadEstimate, HazelcastLogging
  distributed/task/  StoreBlockTask, ComputeBlockTask, CollectBlockTask, ReleaseJobsTask, WorkerReportTask,
                 WorkerReport, WorkerState, WorkerJob, MatmulSerialization
  validation/    SelfTest, ClusterValidation, InProcessClusterTest, Tolerance, FreivaldsVerifier, ReferenceMultiplier
  benchmark/     LocalBenchmark, DistributedBenchmark, *ConfigurationBenchmark, MeasurementRow, settings,
                 MemoryProbe, NetworkCounters, EnvironmentReport, ...
  cli/           CommandLineParser, CommandLine, Mode, Options, SettingsReader, Usage
scripts/
  build.sh           downloads Hazelcast into lib/ (once) and compiles into out/
  common.py          shared helpers of the experiment scripts
  run_local.py       experiment L
  start_worker.sh    experiment M: starts the worker of one machine
  build.ps1, start_worker.ps1   the same two steps for a worker on Windows (PowerShell)
  run_cluster.py     experiment M: baselines + coordinator, run on one machine
  analyze.py         summaries, figures and LaTeX tables of one results directory
results_local/       raw data of experiment L (created by run_local.py)
results_cluster/     raw data of experiment M (created by run_cluster.py)
result2_cluster/     raw data of the earlier run of experiment M with two PCs (desktop + Linux laptop)
report/latex/        report source; generated/ holds the tables and figures written by analyze.py --report
```

## Requirements

* **JDK 21** (`java`, `javac`). The same major version on every machine of experiment M.
* **curl**, for the one-time download of `hazelcast-5.7.0.jar` from Maven Central (`lib/` is not committed).
* **Python 3** with `pandas` and `matplotlib` (`pip install -r requirements.txt`).
* **Linux** for the full protocol: peak and current resident memory come from `/proc/self/status`, network counters from `/proc/net/dev`, the CPU topology from `lscpu`. On other systems the programs run, but those columns are empty.
* Experiment L: about 12 GB of free RAM for the 6-worker layouts (6 workers × 1.5 GB maximum heap + coordinator).
* Experiment M: the machines on one LAN (cable preferred), TCP ports 5701–5710 open between them.

## Build and test

```bash
bash scripts/build.sh                                     # lib/hazelcast-5.7.0.jar + out/
java -cp "out:lib/*" bigdata.matmul.Main test             # self-tests of the kernels (446 checks, no network)
java -cp "out:lib/*" bigdata.matmul.Main test-cluster     # 3 workers inside one JVM: distributed result validated
python3 scripts/run_local.py --quick                      # 2-minute run of the whole pipeline -> results_quick/
python3 scripts/analyze.py results_quick
```

Every benchmark also re-runs the self-tests, and the coordinator validates the distributed result on the real cluster (identity, zero, random matrices bit-identical to the sequential kernel, including fewer rows than workers) before measuring anything.

## Experiment L — one machine

Close other applications and set the CPU governor to `performance` (`sudo cpupower frequency-set -g performance`). Then:

```bash
python3 scripts/run_local.py               # default: 3 launches, n = 1000, 2000, 3000
python3 scripts/analyze.py results_local --report local
```

With P physical cores (detected; override with `--cores`), every launch and size runs, each in a fresh JVM or a fresh cluster:

* `ijk_basic` (only n = 1000 and 2000, `--basic-sizes`), `ikj_sequential`, and `ikj_parallel` with p = every divisor of P (1, 2, 3, 6 on a 6-core CPU);
* `ikj_distributed` with the layouts W×1 for every divisor W of P (strong scaling with single-threaded workers) and every split W×T with W·T = P (1×6, 2×3, 3×2, 6×1 on 6 cores).

Each distributed configuration starts W fresh worker JVMs (`-Xmx1536m`), runs one coordinator JVM (`-Xms3g -Xmx3g`) and stops the workers. Logs of every process are kept in `results_local/logs/`. The script refuses to start if `results_local/raw_measurements.csv` exists.

## Experiment M — several machines

1. On **every** machine: clone this repository at the same commit, run `bash scripts/build.sh` and `java -cp "out:lib/*" bigdata.matmul.Main test`.
2. Find each machine's LAN address (`ip -4 addr`). Open the Hazelcast ports, e.g. on Fedora `sudo firewall-cmd --add-port=5701-5710/tcp` (temporary), on Ubuntu `sudo ufw allow 5701:5710/tcp`.
3. Set the CPU governor to `performance` on every machine and close other applications.
4. Start one worker on **every** machine (the same `--members` list everywhere; `--bind` is that machine's own address):
   ```bash
   bash scripts/start_worker.sh --members 192.168.1.10,192.168.1.11,192.168.1.12 --bind 192.168.1.10
   ```
   Each worker prints `Worker started at ... (N member(s) now)`. Wait until the last one shows all of them.
5. On the first machine (the coordinator also runs there), with T = the physical cores of each machine:
   ```bash
   python3 scripts/run_cluster.py --members 192.168.1.10,192.168.1.11,192.168.1.12 --worker-threads 6
   python3 scripts/analyze.py results_cluster --report cluster
   ```
   For each launch and size it measures, on this machine, the sequential baseline and the parallel method with T threads, then the distributed method with W = 1, 2, 3 workers (the first W listed).
6. Write the machines (CPU, RAM, network: cable or Wi-Fi and its speed) in `results_cluster/machines.txt`; `workers.txt` already holds what each worker reported about itself.

### A worker on Windows

The coordinator and the experiment scripts need Linux, but a worker can run on Windows 10/11 with JDK 21 and git, from PowerShell (not WSL: its internal network makes Hazelcast announce an address the other machines cannot reach):

```powershell
git clone https://github.com/Pancrasi0/Big-Data-Individual-Assignment-IV.git
cd Big-Data-Individual-Assignment-IV
powershell -ExecutionPolicy Bypass -File scripts\build.ps1
java -cp "out;lib\*" bigdata.matmul.Main test
powershell -ExecutionPolicy Bypass -File scripts\start_worker.ps1 -Members 192.168.1.17,192.168.1.27,192.168.1.30 -Bind 192.168.1.30
```

* Note the `;` in the classpath on Windows (`:` on Linux).
* The first time, Windows Firewall asks whether Java may accept connections: allow it on **private** networks, and make sure the Wi-Fi or Ethernet network is marked as private.
* Set the power mode to best performance and keep the laptop on AC power.
* Resident memory (`rss_kb`, `peak_rss_kb`) comes from `/proc` and stays empty for a Windows worker; the live heap after GC and the thread counts are still measured. The CPU model, physical cores and active power plan are asked to PowerShell and `powercfg` and appear in `workers.txt`.

If the machines differ, the equal row blocks make the slowest machine set the pace; the per-worker compute times (`worker_compute_min_ns`, `worker_compute_max_ns`) show this imbalance.

## Inputs

* `java.util.Random`: the same seed gives the same matrices on any JVM. A uses `seed`, B uses `seed+1` (42 and 43). Values are uniform in [1, 2), type `double`.
* All methods and configurations use exactly the same matrices; nothing needs to be downloaded.

## Timing, statistics and memory

* **Timer:** `System.nanoTime()` (monotonic) on the coordinator; the worker kernel time is measured on the worker.
* **Timed region, single JVM:** one call to `multiply`, exactly as in Assignment 3 (inputs and output array created outside; zero-fill of C inside the kernel; pool created outside; task submission and join inside).
* **Timed region, distributed (end-to-end):** from the first byte prepared for the workers until C is complete on the coordinator. Inside: copying the row blocks of A, serialization, transfer, storing on the worker, the worker kernels, returning the C blocks and copying them into C. Outside: generating A and B, starting the JVMs and forming the cluster (reported separately as `phase=setup`), the result verification.
* **Phases:** `distribute_ns + compute_ns + collect_ns = time_ns` (non-overlapping, separated by barriers). `compute_ns` is measured by the coordinator, so it includes sending the compute request and receiving the reply; `worker_compute_min_ns` / `worker_compute_max_ns` are the fastest and slowest worker kernels.
* **Runs:** 2 warm-up runs (written with `phase=warmup`, excluded from the statistics) and 5 measured repetitions per configuration and launch; 3 launches (fresh JVMs / clusters) per configuration.
* **Statistics:** median and IQR inside each launch; the summary of a configuration is the median of its launch medians, with the range of the launch medians as the spread between launches. Speedup `S = T_seq / T`, efficiency `E = S / (W·T)`, both from summary medians; `T / T_par(p)` compares a distributed layout with the parallel method using the same number of threads.
* **Memory** (`phase=memory` rows; `node` = `single_jvm`, `coordinator` or `worker-i@host:port`). These are different quantities and must not be compared as equals:
  * `est_storage_bytes`: matrix data the process must hold (3·8·n² for a single JVM or the coordinator; 8·(n² + 2·rows·n) for a worker);
  * `heap_used_bytes`: live heap after GC — for workers, measured while they hold the data of one multiplication;
  * `rss_kb`, `peak_rss_kb`: current and peak resident set size of the process (`VmRSS`, `VmHWM`).
  * `threads`, `peak_threads`: live and peak number of Java threads of the process (`ThreadMXBean`), including the threads Hazelcast creates internally (network I/O, operation and housekeeping threads) and the JVM's own Java threads, but not its native garbage-collection and JIT-compilation threads; recorded since commit `f0fa43c`.
* **Network:** `payload_sent_bytes` / `payload_received_bytes` are the matrix bytes of one multiplication (computed, no protocol overhead). `net_loopback_bytes`, `net_external_rx_bytes`, `net_external_tx_bytes` are the coordinator machine's interface counters (`/proc/net/dev`) around each repetition: they include protocol overhead and any other traffic of the machine.

## Correctness

* **Self-tests** (`Main test`, and before every benchmark): 2×2 known product, identity and zero matrices, random matrices against an independent `double[][]` reference, bit-identity of every i-k-j variant with the sequential result, row blocks multiplied separately and reassembled (1, 2, 3, 5 blocks) bit-identical to the whole product, row partitioning, Freivalds accept/reject.
* **Cluster validation** (before every distributed benchmark, on the real workers): identity, zero and random matrices (n = 1, 2, 7, 64, 130) bit-identical to the sequential kernel, for every worker count used.
* **Benchmark sizes:** every configuration is checked with Freivalds' test (`verified` = PASS/FAIL); the checksum of C must be identical for all i-k-j configurations of one size. The basic i-j-k method accumulates every element in the same order of k as the i-k-j kernel, so it is bit-identical too: since commit `2c9a730` the self-tests require it (the measurements in `results_local/` were taken with the earlier version, which compared it with the tolerance `|x−y| ≤ 1e-12 + 1e-9·max(|x|,|y|)`; its results were bit-identical anyway).

## Budgets and limits

* `--max-seconds` (240 s) bounds one multiplication; a run that exceeds it is recorded with its real time and `status=TIME_BUDGET_EXCEEDED`, and larger sizes of that configuration as `SKIPPED_TIME_BUDGET`.
* `--mem-budget-mb` bounds the matrices held by the measuring JVM (also capped to 85 % of its heap): `SKIPPED_MEMORY_BUDGET`. An `OutOfMemoryError` is recorded as `OOM`, a failing worker as `WORKER_FAILED`.
* No time is ever invented for these cases.

## Raw data format

`raw_measurements.csv` (one per results directory, all launches):

`method, environment, launch, n, workers, threads_per_worker, total_threads, machines, seed, numeric_type, rep, phase, time_ns, distribute_ns, compute_ns, collect_ns, worker_compute_min_ns, worker_compute_max_ns, payload_sent_bytes, payload_received_bytes, net_loopback_bytes, net_external_rx_bytes, net_external_tx_bytes, node, est_storage_bytes, heap_used_bytes, rss_kb, peak_rss_kb, threads, peak_threads, checksum, verified, status`

* **Phases:** `setup`, `warmup`, `multiply`, `verify`, `memory`.
* `workers` is empty for the single-JVM methods; `machines` counts the distinct hosts of the workers used.
* Next to it: `environment.txt` (hardware, OS, JVM, Hazelcast version and jar SHA-256, settings; `other_load_on_machine` is filled in by hand), `workers.txt` (what every worker reported about its machine), `lscpu.txt`, `lscpu_e.txt`, `java_version.txt`, `git_commit.txt`, the run settings and a run log, and `logs/` with the output of every JVM.

`analyze.py` writes `analysis/` next to it: `summary_runtime.csv` (with speedup, efficiency and the ratio to the parallel method), `summary_phases.csv`, `summary_network.csv`, `summary_memory.csv`, `summary_setup.csv`, `summary_correctness.csv`, `summary_limits.csv`, `summary.md`, the figures `fig_runtime`, `fig_speedup`, `fig_phases` (PDF and PNG) and the LaTeX tables used by the report.

## Generative AI disclosure

Generative AI (Claude, Anthropic) was used for the following:
* designing the distributed implementation and the experiments;
* writing the Java code, the experiment and analysis scripts;
* drafting the report and this README.

The author reviewed the code and ran all experiments on their own machines. The author is responsible for the measurements, their interpretation and the conclusions.
