# Parallel Matrix Multiplication

`MatrixMultPar.multiplyParallel(firstMatrix, secondMatrix)` multiplies compatible
rectangular matrices. A fixed thread pool splits the rows of the result into
contiguous blocks. Workers read the same input matrices but write to different
rows, so they do not need locks. `invokeAll()` waits for all tasks, and
`Future.get()` checks that each task completed without an exception.

## Run

From `tasks/term-1/7`, compile this lab together with the original code from
lab 1 and run the benchmark on JDK 23:

```bash
mkdir -p build
"$HOME/jdk-23.0.2/bin/javac" -d build ../1/MatrixMult.java MatrixMultPar.java
"$HOME/jdk-23.0.2/bin/java" -Xmx192m -cp build MatrixMultPar
```

The default sizes are `800 x 700` and `700 x 800`. Pass `rows inner-size columns`
after `MatrixMultPar` to test other sizes (for example, `1000 800 1000`).

## Selecting the thread count

All variants use the same matrices generated with `Random(42)`. The program runs
both `MatrixMult.multiply()` and `MatrixMult.multiplyOptimized()` from lab 1, plus
parallel variants with 1 to 16 workers on the test machine. The optimized lab 1
method uses the same loop order as the parallel method, so it is the baseline
for the reported speedup. Input generation and result comparison are outside
the measured section; result allocation and pool startup are included.

Each variant is warmed up twice and its result is compared with lab 1. Then it
is timed five times with `System.nanoTime()`, shifting the starting variant in
each round. The table shows the median of the per-variant medians from three
separate JVM runs (AMD Ryzen 7 4800HS, 8 cores / 16 logical processors, WSL,
JDK 23.0.2).

| Variant | Time, ms |
| --- | ---: |
| Lab 1 `multiply` | 1052.41 |
| Lab 1 `multiplyOptimized` | 149.57 |
| Parallel, 1 worker | 156.27 |
| Parallel, 2 workers | 91.15 |
| Parallel, 3 workers | 63.73 |
| Parallel, 4 workers | 51.87 |
| Parallel, 5 workers | 44.15 |
| Parallel, 6 workers | 43.86 |
| Parallel, 7 workers | 41.03 |
| Parallel, 8 workers | 43.73 |
| Parallel, 9 workers | 40.98 |
| Parallel, 10 workers | 38.45 |
| Parallel, 11 workers | 36.49 |
| Parallel, 12 workers | 35.72 |
| Parallel, 13 workers | 37.99 |
| Parallel, 14 workers | 35.81 |
| Parallel, 15 workers | 37.18 |
| Parallel, 16 workers | **34.23** |

The fastest single-run configuration was 11 workers once and 16 workers twice.
Across all three runs, 16 workers gave the lowest median, about 4.37 times faster
than `multiplyOptimized()`. The two-argument method therefore uses up to 16
workers, capped by the number of available processors and result rows. The
three-argument overload allows an explicit thread count. Rerun the benchmark
when changing hardware or matrix sizes; on small matrices, pool startup can
make the parallel method slower than the sequential one.
