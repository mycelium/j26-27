import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatrixMultPar {

    private static final int OPTIMAL_THREADS = 7;

    private static volatile double[][] sink;


    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int threads = Math.min(OPTIMAL_THREADS, Runtime.getRuntime().availableProcessors());
        return multiplyParallel(firstMatrix, secondMatrix, threads);
    }


    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        validate(firstMatrix, secondMatrix, threads);

        int rows = firstMatrix.length;
        int colsA = firstMatrix[0].length;
        int colsB = secondMatrix[0].length;
        double[][] result = new double[rows][colsB];
        int workers = Math.min(threads, rows);

        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Callable<Void>> tasks = new ArrayList<>(workers);
            for (int w = 0; w < workers; w++) {
                int from = (int) ((long) w * rows / workers);
                int to   = (int) ((long) (w + 1) * rows / workers);
                tasks.add(() -> {
                    for (int i = from; i < to; i++) {
                        double[] ai = firstMatrix[i];
                        double[] ri = result[i];
                        for (int k = 0; k < colsA; k++) {
                            double aik = ai[k];
                            double[] bk = secondMatrix[k];
                            for (int j = 0; j < colsB; j++) {
                                ri[j] += aik * bk[j];
                            }
                        }
                    }
                    return null;
                });
            }
            pool.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Multiplication interrupted", e);
        } finally {
            pool.shutdown();
        }
        return result;
    }

    private static void validate(double[][] a, double[][] b, int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("Threads must be positive");
        }
        int colsA = checkMatrix(a);
        checkMatrix(b);
        if (colsA != b.length) {
            throw new IllegalArgumentException( "Dimension mismatch: first has " + colsA + " cols, second has " + b.length + " rows");
        }
    }

    private static int checkMatrix(double[][] m) {
        if (m == null || m.length == 0 || m[0] == null || m[0].length == 0) {
            throw new IllegalArgumentException("Matrix must be non-empty");
        }
        int width = m[0].length;
        for (double[] row : m) {
            if (row == null || row.length != width) {
                throw new IllegalArgumentException("All rows must have the same length");
            }
        }
        return width;
    }

    public static void main(String[] args) {
        int[] sizes = args.length > 0  ? Arrays.stream(args).mapToInt(Integer::parseInt).toArray() : new int[]{1000, 1500};

        int cores = Runtime.getRuntime().availableProcessors();
        int runs = 5;
        Random rng = new Random(42);

        System.out.printf(Locale.ROOT, "Cores: %d, runs per variant: %d%n", cores, runs);

        for (int size : sizes) {
            System.out.printf(Locale.ROOT, "%n=== %d x %d ===%n", size, size);
            double[][] a = randomMatrix(size, rng);
            double[][] b = randomMatrix(size, rng);
            double[][] baseline = MatrixMult.multiply(a, b);

            int maxThreads = Math.min(cores, size);

            // 预热 + 校验。
            for (int t = 0; t <= maxThreads; t++) {
                sink = bench(a, b, t);
                if (!Arrays.deepEquals(baseline, sink)) {
                    throw new IllegalStateException("Mismatch at threads=" + t);
                }
            }

            long[][] times = new long[maxThreads + 1][runs];
            for (int r = 0; r < runs; r++) {
                for (int off = 0; off <= maxThreads; off++) {
                    int t = (r + off) % (maxThreads + 1);
                    long t0 = System.nanoTime();
                    sink = bench(a, b, t);
                    times[t][r] = System.nanoTime() - t0;
                }
            }

            for (long[] row : times) {
                Arrays.sort(row);
            }

            long baseNs = times[0][runs / 2];
            int best = 1;
            System.out.printf(Locale.ROOT, "%-10s %8.2f ms%n", "Lab 1", baseNs / 1e6);
            for (int t = 1; t <= maxThreads; t++) {
                long med = times[t][runs / 2];
                if (med < times[best][runs / 2]) {
                    best = t;
                }
                System.out.printf(Locale.ROOT, "%2d threads %8.2f ms  x%.2f%n",    t, med / 1e6, (double) baseNs / med);
            }
            System.out.println("Optimal: " + best + " thread(s)");
        }
    }

    private static double[][] bench(double[][] a, double[][] b, int threads) {
        return threads == 0 ? MatrixMult.multiply(a, b)  : multiplyParallel(a, b, threads);
    }

    private static double[][] randomMatrix(int n, Random rng) {
        double[][] m = new double[n][n];
        for (double[] row : m) {
            for (int j = 0; j < n; j++) {
                row[j] = rng.nextDouble();
            }
        }
        return m;
    }
}