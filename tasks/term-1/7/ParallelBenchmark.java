import java.util.Arrays;
import java.util.Random;

/**
 * Benchmark for lab 7: parallel vs. single-threaded multiplication
 * and search for the optimal number of threads.
 *
 * Usage: java ParallelBenchmark.java [size] [repeats]
 *   size    - matrix dimension for the thread-count search (default 2048)
 *   repeats - measured runs per configuration, median is reported (default 5)
 */
public class ParallelBenchmark {

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 2048;
        int repeats = args.length > 1 ? Integer.parseInt(args[1]) : 5;
        int cores = Runtime.getRuntime().availableProcessors();

        System.out.println("Logical processors: " + cores);
        System.out.println("JVM: " + System.getProperty("java.version"));
        System.out.println();

        // ---- warm-up (JIT) ----
        System.out.println("Warming up JVM...");
        double[][] wa = randomMatrix(300, 300, 1);
        double[][] wb = randomMatrix(300, 300, 2);
        for (int i = 0; i < 15; i++) {
            MatrixMultPar.multiplyBlocked(wa, wb);
            MatrixMultPar.multiplyParallel(wa, wb, cores);
        }

        // ---- 1. Thread-count search ----
        double[][] A = randomMatrix(size, size, 42);
        double[][] B = randomMatrix(size, size, 43);
        double[][] ref = MatrixMultPar.multiplyBlocked(A, B);

        int[] candidates = candidateThreads(cores);

        System.out.println();
        System.out.println("=== Thread-count search, matrix " + size + "x" + size
                + ", median of " + repeats + " runs ===");
        System.out.printf("%-10s | %-12s | %-10s | %-10s%n",
                "Threads", "Time (ms)", "Speedup", "Efficiency");
        System.out.println("-----------+--------------+------------+-----------");

        double seqMs = median(() -> MatrixMultPar.multiplyBlocked(A, B), repeats);
        System.out.printf("%-10s | %-12.2f | %-10s | %-10s%n", "seq(lab1)", seqMs, "1.00x", "-");

        int bestThreads = 1;
        double bestMs = Double.MAX_VALUE;
        for (int t : candidates) {
            final int threads = t;
            double ms = median(() -> MatrixMultPar.multiplyParallel(A, B, threads), repeats);
            double speedup = seqMs / ms;
            System.out.printf("%-10d | %-12.2f | %-10s | %.0f%%%n",
                    t, ms, String.format("%.2fx", speedup), 100.0 * speedup / t);
            if (ms < bestMs) {
                bestMs = ms;
                bestThreads = t;
            }
        }
        System.out.println();
        System.out.println(">>> Optimal number of threads on this machine: " + bestThreads
                + " (" + String.format("%.2f", bestMs) + " ms)");

        // correctness
        double[][] check = MatrixMultPar.multiplyParallel(A, B, bestThreads);
        System.out.println("Correctness vs lab1 blocked: "
                + (maxDiff(ref, check) < 1e-9 ? "OK" : "MISMATCH"));

        // ---- 2. Comparison for several sizes ----
        System.out.println();
        System.out.println("=== Comparison with lab 1 (parallel uses " + bestThreads + " threads) ===");
        System.out.printf("%-8s | %-14s | %-14s | %-14s | %-12s | %-12s%n",
                "Size", "Simple (ms)", "Blocked (ms)", "Parallel (ms)",
                "vs Blocked", "vs Simple");
        System.out.println("---------+----------------+----------------+----------------+--------------+-------------");

        int[] sizes = {512, 1024, 1536, 2048};
        for (int n : sizes) {
            double[][] X = randomMatrix(n, n, 7);
            double[][] Y = randomMatrix(n, n, 8);
            int reps = n <= 1024 ? repeats : Math.max(3, repeats / 2);
            final int bt = bestThreads;

            // the naive version gets very slow on large matrices -> single run
            double simple = median(() -> MatrixMultPar.multiplySimple(X, Y), n >= 1536 ? 1 : Math.min(reps, 3));
            double blocked = median(() -> MatrixMultPar.multiplyBlocked(X, Y), reps);
            double par = median(() -> MatrixMultPar.multiplyParallel(X, Y, bt), reps);

            System.out.printf("%-8d | %-14.2f | %-14.2f | %-14.2f | %-12s | %-12s%n",
                    n, simple, blocked, par,
                    String.format("%.2fx", blocked / par),
                    String.format("%.2fx", simple / par));
        }
    }

    /** 1, 2, 4, ... up to 2*cores, plus cores itself and cores/2 (sorted, unique). */
    private static int[] candidateThreads(int cores) {
        java.util.TreeSet<Integer> set = new java.util.TreeSet<>();
        for (int t = 1; t <= 2 * cores; t *= 2) set.add(t);
        for (int t = 1; t <= cores; t++) if (cores <= 16 || t % 2 == 0) set.add(t);
        set.add(cores);
        set.add(2 * cores);
        return set.stream().mapToInt(Integer::intValue).toArray();
    }

    private static double median(Runnable r, int repeats) {
        double[] times = new double[repeats];
        for (int i = 0; i < repeats; i++) {
            long t0 = System.nanoTime();
            r.run();
            times[i] = (System.nanoTime() - t0) / 1_000_000.0;
        }
        Arrays.sort(times);
        return times[repeats / 2];
    }

    private static double maxDiff(double[][] X, double[][] Y) {
        double d = 0;
        for (int i = 0; i < X.length; i++)
            for (int j = 0; j < X[0].length; j++)
                d = Math.max(d, Math.abs(X[i][j] - Y[i][j]));
        return d;
    }

    private static double[][] randomMatrix(int rows, int cols, long seed) {
        Random rnd = new Random(seed);
        double[][] M = new double[rows][cols];
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++)
                M[i][j] = rnd.nextDouble();
        return M;
    }
}
