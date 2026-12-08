import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.TreeSet;

public class MatrixMultPar {
    private static final int OPTIMAL_THREADS = 12;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, OPTIMAL_THREADS);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
        validateMatrices(firstMatrix, secondMatrix);
        if (threadCount < 1) {
            throw new IllegalArgumentException("Thread count must be >= 1");
        }

        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        double[][] result = new double[rows][cols];

        int actualThreads = Math.min(threadCount, rows);
        Thread[] threads = new Thread[actualThreads];

        int baseChunk = rows / actualThreads;
        int remainder = rows % actualThreads;
        int currentRow = 0;

        for (int t = 0; t < actualThreads; t++) {
            int startRow = currentRow;
            int endRow = startRow + baseChunk + (t < remainder ? 1 : 0);
            currentRow = endRow;

            threads[t] = new Thread(() -> multiplyRange(firstMatrix, secondMatrix, result, startRow, endRow));
            threads[t].start();
        }

        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Matrix multiplication interrupted", e);
            }
        }

        return result;
    }

    public static double[][] multiplySingleThread(double[][] firstMatrix, double[][] secondMatrix) {
        validateMatrices(firstMatrix, secondMatrix);

        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        double[][] result = new double[rows][cols];

        multiplyRange(firstMatrix, secondMatrix, result, 0, rows);

        return result;
    }

    private static void multiplyRange(double[][] firstMatrix, double[][] secondMatrix, double[][] result,
                                      int startRow, int endRow) {
        int inner = firstMatrix[0].length;
        int cols = secondMatrix[0].length;

        for (int i = startRow; i < endRow; i++) {
            double[] aRow = firstMatrix[i];
            double[] resRow = result[i];
            for (int k = 0; k < inner; k++) {
                double aVal = aRow[k];
                double[] bRow = secondMatrix[k];
                for (int j = 0; j < cols; j++) {
                    resRow[j] += aVal * bRow[j];
                }
            }
        }
    }

    private static void validateMatrices(double[][] a, double[][] b) {
        if (a == null || b == null || a.length == 0 || b.length == 0 || a[0].length == 0 || b[0].length == 0) {
            throw new IllegalArgumentException("Matrices must not be null or empty.");
        }
        if (a[0].length != b.length) {
            throw new IllegalArgumentException(
                    "Incompatible dimensions: " + a[0].length + " != " + b.length
            );
        }
    }

    private static double[][] generateMatrix(int rows, int cols, long seed) {
        Random rnd = new Random(seed);
        double[][] matrix = new double[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = rnd.nextDouble() * 10.0;
            }
        }
        return matrix;
    }

    private static boolean matricesEqual(double[][] a, double[][] b, double eps) {
        if (a.length != b.length || a[0].length != b[0].length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < a[0].length; j++) {
                if (Math.abs(a[i][j] - b[i][j]) > eps) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        int runs = args.length > 1 ? Integer.parseInt(args[1]) : 5;
        int cores = Runtime.getRuntime().availableProcessors();

        System.out.printf("Matrix size: %dx%d\tRuns per config: %d\tLogical cores: %d\tDefault threads: %d%n",
                size, size, runs, cores, OPTIMAL_THREADS);

        double[][] a = generateMatrix(size, size, 42L);
        double[][] b = generateMatrix(size, size, 1337L);

        // Полноценный прогрев JIT-компилятора для обоих методов
        double[][] warmA = generateMatrix(400, 400, 1L);
        double[][] warmB = generateMatrix(400, 400, 2L);
        for (int i = 0; i < 5; i++) {
            multiplySingleThread(warmA, warmB);
            multiplyParallel(warmA, warmB, 1);
            multiplyParallel(warmA, warmB, OPTIMAL_THREADS);
        }

        double[][] expected = null;
        long singleTotalNs = 0;
        for (int r = 0; r < runs; r++) {
            long start = System.nanoTime();
            expected = multiplySingleThread(a, b);
            singleTotalNs += System.nanoTime() - start;
        }
        double singleAvgMs = (singleTotalNs / (double) runs) / 1_000_000.0;
        System.out.printf(Locale.US, "%nSingle-threaded avg time (ms)\t%.2f%n%n", singleAvgMs);

        TreeSet<Integer> threadCounts = new TreeSet<>(Arrays.asList(
                1, 2, 4,
                Math.max(1, cores / 2),
                cores,
                cores + cores / 2,
                cores * 2
        ));

        System.out.printf("Threads\tAvg Time (ms)\tSpeedup\tValid%n");

        int bestThreads = 1;
        double bestTimeMs = Double.MAX_VALUE;

        for (int t : threadCounts) {
            long totalNs = 0;
            double[][] res = null;
            for (int r = 0; r < runs; r++) {
                long start = System.nanoTime();
                res = multiplyParallel(a, b, t);
                totalNs += System.nanoTime() - start;
            }
            double avgMs = (totalNs / (double) runs) / 1_000_000.0;
            double speedup = singleAvgMs / avgMs;
            boolean valid = matricesEqual(expected, res, 1e-6);

            System.out.printf(Locale.US, "%d\t%.2f\t%.2fx\t%s%n",
                    t, avgMs, speedup, valid);

            if (avgMs < bestTimeMs) {
                bestTimeMs = avgMs;
                bestThreads = t;
            }
        }

        System.out.printf(Locale.US, "%nOptimal threads\t%d\t%.2f ms\t%.2fx%n",
                bestThreads, bestTimeMs, singleAvgMs / bestTimeMs);
    }
}