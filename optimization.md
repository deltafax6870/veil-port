# Veil: optimization report

[README](README.md) · [Benchmark contribution guide](CONTRIBUTING.md)

## Recorded results

“Original” means the compatible native baseline before the measured optimization.
It does not compare a running Minecraft 1.21.1 instance with Minecraft 26.1.2.
The numbers describe only the operation named in each row.

| Measured operation | Unit | Original median | Optimized median | Samples per variant |
|---|---|---:|---:|---:|
| Draw binding allocation | bytes / scope | 160.043 | 0.0432 | 1 |

![Original versus optimized measurements](benchmarks/results/original-vs-optimized.svg)

[Raw measured CSV](benchmarks/results/matched-comparison.csv) · [Normalized plotting data](benchmarks/results/comparison.csv) · [Machine-readable summary](benchmarks/results/summary.json)

## What changed and what was measured

The retained matched native GPU-context fixture measures transient allocation
while entering and leaving native draw-binding scopes. The measurement covers
10,000 scopes after 5,000 warmup iterations in the same native context setup.
The runtime source is
port-26.1.2/src/gpuRuntime/java/portchecks/gpu/NativeDrawContextAllocationChecks.java.

The optimized path avoids repeated binding-holder allocation during these scopes.
Context restoration and lifecycle validation remain separate correctness gates;
an allocation improvement is not permission to leak GL state or cross thread
ownership boundaries. The existing native fixture must still run with a valid
compatible graphics context.

## Statistical limits

There is one retained aggregate per variant, so the chart contains no invented
confidence interval. The optimized aggregate includes 432 bytes across all
10,000 scopes: this residual should not be rounded into a claim that the entire
renderer allocates zero bytes. These are operation allocation numbers, not GPU
memory, whole-game retained heap, or FPS.

## Recreate the plot

Install the plotting requirements in a separate Python environment, then run:

```sh
python3 -m pip install -r benchmarks/requirements.txt
python3 benchmarks/plot.py
```

The plotting script reads only committed comparison.csv. It does not inspect local
logs, authentication, launcher configuration, user directories, or network data.
Bars represent medians, dots show individual retained samples, and whiskers show
the interquartile range when enough samples are present. A single aggregate is
shown as a scalar with no invented uncertainty. SVG and PNG outputs are retained.

## Privacy and interpretation

Committed data retains sample numbers, units, game/toolchain versions, source
revisions, and integrity hashes. Names, player IDs, IP/MAC addresses, hostnames,
absolute workspace paths, tokens, and credentials are omitted. Original creator
attribution and license notices remain intact in the source repository.

Allocation is newly allocated bytes on the measuring thread; it is not retained
heap, RSS, or GPU memory. CPU time is not player-visible network latency. A cache
can reduce allocation while retaining memory, and multithreading can add overhead.
Neither a successful build nor a shorter startup log is a performance benchmark.
Full-modpack TPS, FPS, memory, and multiplayer behavior need their own matched
workloads before those broader improvements can be claimed.
