import java.util.Arrays;

public class MatrixMultPar {
    private static final int THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final int RUNS = 3;

    // Lab1 i-k-j
    public static double[][] multiplyOpt(double[][] firstMatrix, double[][] secondMatrix) {
        if (firstMatrix[0].length != secondMatrix.length) {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }

        double[][] resultMatrix = new double[firstMatrix.length][secondMatrix[0].length];

        for (int i = 0; i < firstMatrix.length; i++) {
            for (int k = 0; k < secondMatrix.length; k++) {
                double val = firstMatrix[i][k];
                for (int j = 0; j < secondMatrix[0].length; j++) {
                    resultMatrix[i][j] += val * secondMatrix[k][j];
                }
            }
        }
        return resultMatrix;
    }

    public static double[][] createSeqMatrix(int rows, int cols) {
        double[][] matrix = new double[rows][cols];
        int counter = 1;

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = counter;
                counter++;
            }
        }
        return matrix;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, THREAD_COUNT);
    }

    public static double[][] multiplyParallel(double[][] first, double[][] second, int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException("Invalid thread count");
        }
        int colsA = columns(first);
        int colsB = columns(second);
        if (colsA != second.length) {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }

        double[][] result = new double[first.length][colsB];
        int count = Math.min(threadCount, first.length);
        Thread[] threads = new Thread[count];

        for (int t = 0; t < count; t++) {
            int start = t;
            threads[t] = new Thread(() -> multiplyRows(first, second, result, start, count));
            threads[t].start();
        }

        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Multiplication interrupted", e);
        }
        return result;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result, int start, int step) {
        for (int i = start; i < first.length; i += step) {
            for (int k = 0; k < second.length; k++) {
                double val = first[i][k];
                for (int j = 0; j < second[0].length; j++) {
                    result[i][j] += val * second[k][j];
                }
            }
        }
    }

    private static int columns(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Empty matrix");
        }
        for (double[] row : matrix) {
            if (row == null || row.length != matrix[0].length) {
                throw new IllegalArgumentException("Matrix must be rectangular");
            }
        }
        return matrix[0].length;
    }

    private static void checkResult(double[][] expected, double[][] actual) {
        if (expected.length != actual.length) {
            throw new IllegalStateException("Result dimensions differ");
        }
        for (int i = 0; i < expected.length; i++) {
            if (expected[i].length != actual[i].length) {
                throw new IllegalStateException("Result dimensions differ");
            }
            for (int j = 0; j < expected[i].length; j++) {
                if (expected[i][j] != actual[i][j]) {
                    throw new IllegalStateException("Results differ");
                }
            }
        }
    }

    private static double measure(double[][] a, double[][] b, int threads, double[][] expected) {
        long[] times = new long[RUNS];

        for (int run = 0; run <= RUNS; run++) {
            long start = System.nanoTime();
            double[][] result = threads == 0 ? multiplyOpt(a, b) : multiplyParallel(a, b, threads);
            long elapsed = System.nanoTime() - start;

            checkResult(expected, result);
            if (run > 0) {
                times[run - 1] = elapsed;
            }
        }
        Arrays.sort(times);
        return times[RUNS / 2] / 1_000_000.0;
    }

    public static void main(String[] args) {
        int rows = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        int cols = args.length > 1 ? Integer.parseInt(args[1]) : 2000;
        int processors = Runtime.getRuntime().availableProcessors();
        int maxThreads = args.length > 2 ? Integer.parseInt(args[2]) : processors;

        if (args.length > 3 || rows < 1 || cols < 1 || maxThreads < 1) {
            throw new IllegalArgumentException("Usage: java MatrixMultPar [rows] [cols] [maxThreads]");
        }

        double[][] a = createSeqMatrix(rows, cols);
        double[][] b = createSeqMatrix(cols, rows);
        double[][] expected = multiplyOpt(a, b);

        System.out.printf("Matrices: %d x %d and %d x %d%n", rows, cols, cols, rows);
        System.out.println("Available processors: " + processors);

        double singleTime = measure(a, b, 0, expected);
        System.out.printf("Lab 1: %.2f ms%n", singleTime);

        int bestThreads = 1;
        double bestTime = Double.POSITIVE_INFINITY;
        for (int t = 1; t <= Math.min(maxThreads, rows); t++) {
            double time = measure(a, b, t, expected);
            System.out.printf("%2d threads: %8.2f ms (%.2fx)%n", t, time, singleTime / time);
            if (time < bestTime) {
                bestTime = time;
                bestThreads = t;
            }
        }

        System.out.printf("Best: %d threads (%.2f ms)%n", bestThreads, bestTime);
        System.out.printf("Speedup: %.2fx%n", singleTime / bestTime);
    }
}
