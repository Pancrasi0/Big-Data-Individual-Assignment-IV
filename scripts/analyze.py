#!/usr/bin/env python3
"""Summaries, figures and LaTeX tables from one results directory (results_local, results_cluster, ...).

    python3 scripts/analyze.py results_local
    python3 scripts/analyze.py results_local --report local     # also copies tables/figures into the report

Statistics (same protocol as Assignment 3): for every launch, the median and IQR of its measured
repetitions; for every configuration, the median of its launch medians, with the range (min-max)
of the launch medians as the spread between launches. Warm-up runs are excluded but kept in the CSV.
"""

import argparse
import shutil
import sys
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
import matplotlib.ticker  # noqa: E402
import numpy as np  # noqa: E402
import pandas as pd  # noqa: E402

REPOSITORY = Path(__file__).resolve().parent.parent
REPORT_GENERATED = REPOSITORY / "report" / "latex" / "generated"

NANOS_PER_MILLI = 1e6
BYTES_PER_MB = 1e6
KIB_PER_MIB = 1024
MEASURED_PHASE = "multiply"
OK_STATUS = "OK"
PASS = "PASS"
SEQUENTIAL = "ikj_sequential"
PARALLEL = "ikj_parallel"
BASIC = "ijk_basic"
DISTRIBUTED = "ikj_distributed"
SINGLE_THREAD = 1
CHECKSUM_RELATIVE_TOLERANCE = 1e-9
QUARTILE_LOW, QUARTILE_HIGH = 0.25, 0.75

CONFIG_COLUMNS = ["method", "n", "workers", "threads_per_worker", "total_threads", "machines"]
PHASE_COLUMNS = ["distribute_ns", "compute_ns", "collect_ns"]
THREAD_COLUMNS = ["threads", "peak_threads"]

# Reference categorical palette (light mode), first three slots: validated all-pairs for CVD.
BLUE, ORANGE, AQUA = "#257de0", "#f47230", "#00b894"
TEXT, TEXT_SECONDARY, GRID = "#191919", "#666666", "#e6e6e6"
LINE_WIDTH, MARKER_SIZE = 2.0, 7
LEGEND_ROOM = 0.88
LOG_TICK_STEPS = (1.0, 2.0, 5.0)


# ---------------------------------------------------------------- loading

def load(results_dir):
    frame = pd.read_csv(results_dir / "raw_measurements.csv")
    frame["workers"] = frame["workers"].fillna(0).astype(int)
    return frame


def measured(frame):
    return frame[(frame["phase"] == MEASURED_PHASE) & (frame["status"] == OK_STATUS)]


def is_distributed(frame):
    return frame["method"] == DISTRIBUTED


# ---------------------------------------------------------------- statistics

def interquartile_range(values):
    return values.quantile(QUARTILE_HIGH) - values.quantile(QUARTILE_LOW)


def per_launch(frame, value_column):
    grouped = measured(frame).groupby(CONFIG_COLUMNS + ["launch"])[value_column]
    return grouped.agg(launch_median="median", launch_iqr=interquartile_range, samples="count").reset_index()


def summarise(frame, value_column):
    """Median of the launch medians, range of the launch medians, launches and samples per configuration."""
    launches = per_launch(frame, value_column)
    grouped = launches.groupby(CONFIG_COLUMNS)
    summary = grouped.agg(median=("launch_median", "median"), launch_min=("launch_median", "min"),
                          launch_max=("launch_median", "max"), launches=("launch", "nunique"),
                          samples=("samples", "sum"),
                          worst_iqr_pct=("launch_iqr", "max")).reset_index()
    summary["worst_iqr_pct"] = 100 * summary["worst_iqr_pct"] / summary["median"]
    return summary


def runtime_summary(frame):
    summary = summarise(frame, "time_ns")
    for column in ["median", "launch_min", "launch_max"]:
        summary[column + "_ms"] = summary.pop(column) / NANOS_PER_MILLI
    return summary.sort_values(["n", "method", "workers", "total_threads"]).reset_index(drop=True)


def add_speedups(runtime):
    """S = T_seq(n) / T and E = S / total threads; for distributed, also the ratio to the parallel method."""
    sequential = runtime[runtime["method"] == SEQUENTIAL].set_index("n")["median_ms"]
    parallel = runtime[runtime["method"] == PARALLEL].set_index(["n", "total_threads"])["median_ms"]
    runtime["speedup"] = runtime["n"].map(sequential) / runtime["median_ms"]
    runtime["efficiency"] = runtime["speedup"] / runtime["total_threads"]
    runtime["vs_parallel_same_threads"] = [
        row.median_ms / parallel.get((row.n, row.total_threads), np.nan) if row.method == DISTRIBUTED else np.nan
        for row in runtime.itertuples()]
    return runtime


def phase_summary(frame):
    """Median of the launch medians of every phase of the distributed method."""
    distributed = frame[is_distributed(frame)]
    if distributed.empty:
        return pd.DataFrame()
    parts = []
    for column in PHASE_COLUMNS + ["worker_compute_min_ns", "worker_compute_max_ns", "time_ns"]:
        summary = summarise(distributed, column)[CONFIG_COLUMNS + ["median"]]
        parts.append(summary.rename(columns={"median": column.replace("_ns", "_ms")}))
    phases = parts[0]
    for part in parts[1:]:
        phases = phases.merge(part, on=CONFIG_COLUMNS)
    for column in [c for c in phases.columns if c.endswith("_ms")]:
        phases[column] = phases[column] / NANOS_PER_MILLI
    phases = phases.rename(columns={"time_ms": "end_to_end_ms"})
    phases["communication_share_pct"] = 100 * (phases["distribute_ms"] + phases["collect_ms"]) / phases["end_to_end_ms"]
    phases["worker_imbalance"] = phases["worker_compute_max_ms"] / phases["worker_compute_min_ms"]
    return phases.sort_values(["n", "total_threads", "workers"]).reset_index(drop=True)


def network_summary(frame):
    distributed = measured(frame[is_distributed(frame)])
    if distributed.empty:
        return pd.DataFrame()
    distributed = distributed.assign(
        measured_bytes=distributed["net_loopback_bytes"].fillna(0)
        + distributed["net_external_rx_bytes"].fillna(0) + distributed["net_external_tx_bytes"].fillna(0),
        payload_bytes=distributed["payload_sent_bytes"] + distributed["payload_received_bytes"],
        distribute_rate=distributed["payload_sent_bytes"] / (distributed["distribute_ns"] / 1e9))
    grouped = distributed.groupby(CONFIG_COLUMNS)
    network = grouped.agg(payload_mb=("payload_bytes", "median"),
                          loopback_mb=("net_loopback_bytes", "median"),
                          external_rx_mb=("net_external_rx_bytes", "median"),
                          external_tx_mb=("net_external_tx_bytes", "median"),
                          measured_mb=("measured_bytes", "median"),
                          distribute_rate_mb_s=("distribute_rate", "median")).reset_index()
    for column in ["payload_mb", "loopback_mb", "external_rx_mb", "external_tx_mb", "measured_mb",
                   "distribute_rate_mb_s"]:
        network[column] = network[column] / BYTES_PER_MB
    network["measured_over_payload"] = network["measured_mb"] / network["payload_mb"]
    return network.sort_values(["n", "total_threads", "workers"]).reset_index(drop=True)


def complete_sum(values):
    """Sum over the processes; NaN if any of them has no value (a Windows worker does not report its RSS)."""
    return values.sum(skipna=False)


def memory_summary(frame):
    memory = frame[frame["phase"] == "memory"].copy()
    for column in THREAD_COLUMNS:
        if column not in memory:
            memory[column] = np.nan  # results measured before thread counts were recorded
    memory["role"] = np.where(memory["node"].str.startswith("worker"), "workers", memory["node"])
    per_launch_role = memory.groupby(CONFIG_COLUMNS + ["launch", "role"]).agg(
        est_storage_mb=("est_storage_bytes", "sum"), heap_mb=("heap_used_bytes", "sum"),
        heap_max_node_mb=("heap_used_bytes", "max"), rss_mib=("rss_kb", complete_sum),
        peak_rss_mib=("peak_rss_kb", complete_sum), threads=("threads", complete_sum),
        peak_threads=("peak_threads", complete_sum)).reset_index()
    summary = per_launch_role.groupby(CONFIG_COLUMNS + ["role"]).median(numeric_only=True).reset_index()
    for column in ["est_storage_mb", "heap_mb", "heap_max_node_mb"]:
        summary[column] = summary[column] / BYTES_PER_MB
    for column in ["rss_mib", "peak_rss_mib"]:
        summary[column] = summary[column] / KIB_PER_MIB
    return summary.drop(columns=["launch"]).sort_values(["n", "method", "total_threads", "workers", "role"])


def setup_summary(frame):
    setup = frame[frame["phase"] == "setup"]
    if setup.empty:
        return pd.DataFrame()
    grouped = setup.groupby(["workers", "machines"])["time_ns"]
    summary = grouped.agg(median="median", minimum="min", maximum="max", count="count").reset_index()
    for column in ["median", "minimum", "maximum"]:
        summary[column + "_s"] = summary.pop(column) / 1e9
    return summary


def correctness_summary(frame):
    verify = frame[frame["phase"] == "verify"]
    rows = []
    for size, group in verify.groupby("n"):
        bit_identical_methods = group[group["method"] != BASIC]
        reference = bit_identical_methods["checksum"].iloc[0] if not bit_identical_methods.empty else np.nan
        basic = group[group["method"] == BASIC]["checksum"]
        rows.append({
            "n": size, "verifications": len(group), "passed": int((group["verified"] == PASS).sum()),
            "distinct_ikj_checksums": bit_identical_methods["checksum"].nunique(),
            "ikj_checksum": reference,
            "basic_max_relative_difference": (np.abs(basic - reference) / abs(reference)).max()
            if not basic.empty else np.nan})
    return pd.DataFrame(rows)


def limits_summary(frame):
    not_ok = frame[frame["status"] != OK_STATUS]
    longest = measured(frame).groupby(CONFIG_COLUMNS)["time_ns"].max().max() / 1e9
    return not_ok, longest


# ---------------------------------------------------------------- figures

def style_axes(axis):
    axis.grid(True, which="major", color=GRID, linewidth=0.8)
    axis.set_axisbelow(True)
    for side in ["top", "right"]:
        axis.spines[side].set_visible(False)
    for side in ["left", "bottom"]:
        axis.spines[side].set_color(TEXT_SECONDARY)
    axis.tick_params(colors=TEXT_SECONDARY, labelcolor=TEXT)


def use_plain_ticks(axis, x_values, y_log=True):
    """Ticks at the measured thread counts and plain numbers instead of powers."""
    axis.set_xticks(sorted(set(x_values)))
    axis.xaxis.set_major_formatter(matplotlib.ticker.ScalarFormatter())
    axis.xaxis.set_minor_formatter(matplotlib.ticker.NullFormatter())
    if y_log:
        axis.yaxis.set_major_locator(matplotlib.ticker.LogLocator(base=10, subs=LOG_TICK_STEPS))
        axis.yaxis.set_major_formatter(matplotlib.ticker.FuncFormatter(lambda value, _: f"{value:g}"))
        axis.yaxis.set_minor_formatter(matplotlib.ticker.NullFormatter())


def figure_legend(figure, axes):
    handles, labels = axes[0].get_legend_handles_labels()
    figure.legend(handles, labels, loc="upper center", ncol=len(labels), fontsize=8, frameon=False)
    figure.tight_layout(rect=(0, 0, 1, LEGEND_ROOM))


def save(figure, out_dir, name):
    for extension in ["pdf", "png"]:
        figure.savefig(out_dir / f"{name}.{extension}", dpi=160)
    plt.close(figure)


def size_panels(sizes):
    figure, axes = plt.subplots(1, len(sizes), figsize=(4.2 * len(sizes), 3.6), squeeze=False)
    return figure, list(axes[0])


def plot_series(axis, data, x, y, color, label, style="-", marker="o", spread=True):
    if data.empty:
        return
    data = data.sort_values(x)
    axis.plot(data[x], data[y], style, color=color, marker=marker, markersize=MARKER_SIZE, linewidth=LINE_WIDTH,
              label=label, markeredgecolor="white", markeredgewidth=1.0)
    if spread and "launch_min_ms" in data and y == "median_ms":
        axis.vlines(data[x], data["launch_min_ms"], data["launch_max_ms"], color=color, linewidth=1.2)


def strong_scaling_series(runtime, size):
    at_size = runtime[runtime["n"] == size]
    parallel = at_size[at_size["method"] == PARALLEL]
    distributed = at_size[(at_size["method"] == DISTRIBUTED) & (at_size["threads_per_worker"] == SINGLE_THREAD)]
    hybrid = at_size[(at_size["method"] == DISTRIBUTED) & (at_size["threads_per_worker"] > SINGLE_THREAD)]
    return at_size, parallel, distributed, hybrid


def figure_runtime(runtime, out_dir):
    sizes = sorted(runtime["n"].unique())
    figure, axes = size_panels(sizes)
    for axis, size in zip(axes, sizes):
        at_size, parallel, distributed, hybrid = strong_scaling_series(runtime, size)
        plot_series(axis, parallel, "total_threads", "median_ms", BLUE, "parallel (threads, 1 JVM)")
        plot_series(axis, distributed, "total_threads", "median_ms", ORANGE, "distributed, W workers x 1 thread",
                    style="--", marker="s")
        if not hybrid.empty:
            axis.scatter(hybrid["total_threads"], hybrid["median_ms"], color=AQUA, marker="D", s=50, zorder=3,
                         edgecolors="white", label="distributed, W x T (T > 1)")
            for row in hybrid.itertuples():
                axis.annotate(f"{row.workers}x{row.threads_per_worker}", (row.total_threads, row.median_ms),
                              textcoords="offset points", xytext=(6, -3), fontsize=7, color=TEXT_SECONDARY)
        sequential = at_size[at_size["method"] == SEQUENTIAL]["median_ms"]
        if not sequential.empty:
            axis.axhline(sequential.iloc[0], color=TEXT_SECONDARY, linestyle=":", linewidth=1.2)
            axis.annotate("sequential", (1.0, sequential.iloc[0]), xycoords=("axes fraction", "data"),
                          textcoords="offset points", xytext=(-2, 3), ha="right", fontsize=7, color=TEXT_SECONDARY)
        axis.set_xscale("log", base=2)
        axis.set_yscale("log")
        use_plain_ticks(axis, at_size[at_size["method"].isin([PARALLEL, DISTRIBUTED])]["total_threads"])
        axis.set_title(f"n = {size}", color=TEXT, fontsize=10)
        axis.set_xlabel("total threads (workers x threads per worker)", fontsize=8)
        style_axes(axis)
    axes[0].set_ylabel("end-to-end time per multiplication (ms)", fontsize=8)
    figure_legend(figure, axes)
    save(figure, out_dir, "fig_runtime")


def figure_speedup(runtime, phases, out_dir):
    sizes = sorted(runtime["n"].unique())
    figure, axes = size_panels(sizes)
    for axis, size in zip(axes, sizes):
        _, parallel, distributed, _ = strong_scaling_series(runtime, size)
        threads = sorted(set(parallel["total_threads"]) | set(distributed["total_threads"]))
        if threads:
            axis.plot(threads, threads, color=TEXT_SECONDARY, linestyle=":", linewidth=1.2, label="ideal S = p")
        plot_series(axis, parallel, "total_threads", "speedup", BLUE, "parallel", spread=False)
        plot_series(axis, distributed, "total_threads", "speedup", ORANGE, "distributed, end-to-end",
                    style="--", marker="s", spread=False)
        compute_only = phases[(phases["n"] == size) & (phases["threads_per_worker"] == SINGLE_THREAD)]
        sequential = runtime[(runtime["n"] == size) & (runtime["method"] == SEQUENTIAL)]["median_ms"]
        if not compute_only.empty and not sequential.empty:
            compute_only = compute_only.assign(compute_speedup=sequential.iloc[0] / compute_only["compute_ms"])
            plot_series(axis, compute_only, "total_threads", "compute_speedup", AQUA,
                        "distributed, compute phase only", style="-.", marker="^", spread=False)
        axis.set_xscale("log", base=2)
        axis.set_yscale("log", base=2)
        use_plain_ticks(axis, threads or [SINGLE_THREAD])
        axis.set_title(f"n = {size}", color=TEXT, fontsize=10)
        axis.set_xlabel("total threads p", fontsize=8)
        style_axes(axis)
    axes[0].set_ylabel("speedup over the sequential baseline", fontsize=8)
    figure_legend(figure, axes)
    save(figure, out_dir, "fig_speedup")


def figure_phases(phases, out_dir):
    if phases.empty:
        return
    sizes = sorted(phases["n"].unique())
    figure, axes = size_panels(sizes)
    for axis, size in zip(axes, sizes):
        at_size = phases[phases["n"] == size].sort_values(["total_threads", "workers"])
        labels = [f"{row.workers}x{row.threads_per_worker}" + (f"\n{row.machines} m" if row.machines > 1 else "")
                  for row in at_size.itertuples()]
        positions = np.arange(len(at_size))
        bottom = np.zeros(len(at_size))
        for column, color, label in [("distribute_ms", BLUE, "distribute"), ("compute_ms", ORANGE, "compute"),
                                     ("collect_ms", AQUA, "collect")]:
            values = at_size[column].to_numpy()
            axis.bar(positions, values, bottom=bottom, color=color, label=label, width=0.7,
                     edgecolor="white", linewidth=1.0)
            bottom += values
        axis.set_xticks(positions, labels, fontsize=7)
        axis.set_title(f"n = {size}", color=TEXT, fontsize=10)
        axis.set_xlabel("layout W x T (workers x threads per worker)", fontsize=8)
        style_axes(axis)
    axes[0].set_ylabel("median phase time (ms)", fontsize=8)
    figure_legend(figure, axes)
    save(figure, out_dir, "fig_phases")


# ---------------------------------------------------------------- LaTeX tables

LATEX_SPECIAL_CHARACTERS = {"\\": r"\textbackslash{}", "&": r"\&", "%": r"\%", "$": r"\$", "#": r"\#",
                            "_": r"\_", "{": r"\{", "}": r"\}", "~": r"\textasciitilde{}",
                            "^": r"\textasciicircum{}", "|": r"\textbar{}\allowbreak{}", "/": r"/\allowbreak{}", ",": r",\allowbreak{}"}


def latex_escape(text):
    return "".join(LATEX_SPECIAL_CHARACTERS.get(character, character) for character in str(text))


def config_label(row):
    if row.method == DISTRIBUTED:
        machines = f", {row.machines} machines" if row.machines > 1 else ""
        return f"Distributed {row.workers}$\\times${row.threads_per_worker}{machines}"
    return {BASIC: "Basic i-j-k", SEQUENTIAL: "Sequential i-k-j"}.get(
        row.method, f"Parallel, {row.threads_per_worker} thr.")


def write_runtime_table(runtime, path):
    lines = [r"\begin{tabular}{@{}lrrrrrr@{}}", r"\toprule",
             r"Configuration & $p$ & Median (ms) & Launch range (ms) & $S$ & $E$ & $T/T_{\mathrm{par}}(p)$ \\",
             r"\midrule"]
    for size, group in runtime.groupby("n"):
        lines.append(rf"\multicolumn{{7}}{{@{{}}l}}{{\textbf{{$n = {size}$}}}} \\")
        for row in group.itertuples():
            ratio = "" if np.isnan(row.vs_parallel_same_threads) else f"{row.vs_parallel_same_threads:.2f}"
            lines.append(f"{config_label(row)} & {row.total_threads} & {row.median_ms:.1f} & "
                         f"{row.launch_min_ms:.1f}--{row.launch_max_ms:.1f} & {row.speedup:.2f} & "
                         f"{row.efficiency:.2f} & {ratio} \\\\")
        lines.append(r"\addlinespace")
    lines += [r"\bottomrule", r"\end{tabular}"]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def write_phase_table(phases, network, path):
    if phases.empty:
        return
    merged = phases.merge(network[CONFIG_COLUMNS + ["payload_mb", "measured_mb", "distribute_rate_mb_s"]],
                          on=CONFIG_COLUMNS, how="left")
    lines = [r"\begin{tabular}{@{}llrrrrrrrr@{}}", r"\toprule",
             r"$n$ & $W\times T$ & Distribute & Compute & Collect & End-to-end & Comm.\ (\%) & "
             r"Imbalance & Payload (MB) & Measured (MB) \\", r"\midrule"]
    for row in merged.itertuples():
        machines = f" ({row.machines} m)" if row.machines > 1 else ""
        lines.append(f"{row.n} & {row.workers}$\\times${row.threads_per_worker}{machines} & "
                     f"{row.distribute_ms:.1f} & {row.compute_ms:.1f} & {row.collect_ms:.1f} & "
                     f"{row.end_to_end_ms:.1f} & {row.communication_share_pct:.1f} & {row.worker_imbalance:.3f} & "
                     f"{row.payload_mb:.0f} & {row.measured_mb:.0f} \\\\")
    lines += [r"\bottomrule", r"\end{tabular}"]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def write_memory_table(memory, path):
    """Only the largest size, so that the table fits on one page; summary_memory.csv holds every size."""
    memory = memory[memory["n"] == memory["n"].max()]
    with_threads = memory["threads"].notna().any()
    thread_header = r" & \shortstack{Threads\\sum}" if with_threads else ""
    lines = [r"\begin{tabular}{@{}lllrrrr" + ("r" if with_threads else "") + r"@{}}", r"\toprule",
             r"$n$ & Configuration & Process(es) & \shortstack{Estimated\\storage (MB)} & "
             r"\shortstack{Live heap\\after GC (MB)} & \shortstack{Largest heap\\one process (MB)} & "
             r"\shortstack{RSS\\sum (MiB)}" + thread_header + r" \\", r"\midrule"]
    for row in memory.itertuples():
        rss = "--" if np.isnan(row.rss_mib) else f"{row.rss_mib:.0f}"
        threads = (" & --" if np.isnan(row.threads) else f" & {row.threads:.0f}") if with_threads else ""
        lines.append(f"{row.n} & {config_label(row)} & {latex_escape(row.role)} & {row.est_storage_mb:.0f} & "
                     f"{row.heap_mb:.1f} & {row.heap_max_node_mb:.1f} & {rss}{threads} \\\\")
    lines += [r"\bottomrule", r"\end{tabular}"]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


ENVIRONMENT_ROWS = [("CPU", "cpu_model"), ("Physical cores per socket", "physical_cores_per_socket"),
                    ("Logical processors", "logical_processors"), ("RAM (bytes)", "total_ram_bytes"),
                    ("Operating system", ("os.name", "os.version", "os.arch")),
                    ("JVM", ("java.vm.name", "java.version")), ("JVM flags (first process)", "jvm_input_arguments"),
                    ("Hazelcast", "hazelcast_version"), ("CPU governor", "cpu_scaling_governor"),
                    ("Other load", "other_load_on_machine"), ("Recorded", "timestamp_utc")]


def read_key_values(path):
    values = {}
    if path.exists():
        for line in path.read_text(encoding="utf-8").splitlines():
            key, separator, value = line.partition(" = ")
            if separator:
                values[key.strip()] = value.strip()
    return values


def write_environment_table(results_dir, path):
    values = read_key_values(results_dir / "environment.txt")
    lines = [r"\begin{tabularx}{\linewidth}{@{}lX@{}}", r"\toprule", r"Item & Value \\", r"\midrule"]
    for label, keys in ENVIRONMENT_ROWS:
        keys = keys if isinstance(keys, tuple) else (keys,)
        value = " ".join(values.get(key, "?") for key in keys)
        lines.append(f"{label} & {latex_escape(value)} \\\\")
    workers_file = results_dir / "workers.txt"
    if workers_file.exists():
        hosts = sorted({line.split("host=")[1].split(";")[0] for line in workers_file.read_text().splitlines()
                        if "host=" in line})
        lines.append(f"Worker hosts & {latex_escape(', '.join(hosts))} \\\\")
    lines += [r"\bottomrule", r"\end{tabularx}"]
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


# ---------------------------------------------------------------- report

def write_markdown(out_dir, tables):
    lines = ["# Analysis summary", ""]
    for title, table in tables.items():
        lines += [f"## {title}", "", table.to_string(index=False) if not table.empty else "(none)", ""]
    (out_dir / "summary.md").write_text("\n".join(lines), encoding="utf-8")


def copy_to_report(out_dir, prefix):
    target = REPORT_GENERATED / prefix
    target.mkdir(parents=True, exist_ok=True)
    for path in list(out_dir.glob("*.tex")) + list(out_dir.glob("fig_*.pdf")):
        shutil.copy(path, target / path.name)
    print(f"Copied tables and figures to {target}")


def analyse(results_dir, report_prefix):
    out_dir = results_dir / "analysis"
    out_dir.mkdir(exist_ok=True)
    frame = load(results_dir)
    runtime = add_speedups(runtime_summary(frame))
    phases = phase_summary(frame)
    network = network_summary(frame)
    memory = memory_summary(frame)
    setup = setup_summary(frame)
    correctness = correctness_summary(frame)
    not_ok, longest_seconds = limits_summary(frame)

    tables = {"Runtime, speedup and efficiency": runtime, "Distributed phases": phases,
              "Data volume per multiplication": network, "Memory": memory, "Cluster setup": setup,
              "Correctness": correctness, "Rows with a status other than OK": not_ok}
    for name, table in zip(["summary_runtime", "summary_phases", "summary_network", "summary_memory",
                            "summary_setup", "summary_correctness", "summary_limits"], tables.values()):
        table.to_csv(out_dir / f"{name}.csv", index=False)
    write_markdown(out_dir, tables)

    figure_runtime(runtime, out_dir)
    figure_speedup(runtime, phases, out_dir)
    figure_phases(phases, out_dir)
    write_runtime_table(runtime, out_dir / "table_runtime.tex")
    write_phase_table(phases, network, out_dir / "table_phases.tex")
    write_memory_table(memory, out_dir / "table_memory.tex")
    write_environment_table(results_dir, out_dir / "table_environment.tex")

    print(f"Configurations: {len(runtime)}; launches: {sorted(frame['launch'].unique())}; "
          f"verifications passed: {int(correctness['passed'].sum())}/{int(correctness['verifications'].sum())}; "
          f"distinct i-k-j checksums per size: {correctness['distinct_ikj_checksums'].tolist()}; "
          f"rows not OK: {len(not_ok)}; longest sample: {longest_seconds:.2f} s")
    print(f"Wrote {out_dir}")
    if report_prefix:
        copy_to_report(out_dir, report_prefix)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("results_dir", type=Path)
    parser.add_argument("--report", default=None,
                        help="copy tables and figures into report/latex/generated/<REPORT>")
    args = parser.parse_args()
    if not (args.results_dir / "raw_measurements.csv").exists():
        sys.exit(f"No raw_measurements.csv in {args.results_dir}")
    analyse(args.results_dir, args.report)


if __name__ == "__main__":
    main()
