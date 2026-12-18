import java.util.Arrays;
import java.util.Random;

public class MatrixMultPar {

    private static int threadCount = Math.min(12, Runtime.getRuntime().availableProcessors());

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, threadCount);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix,
                                              int numberOfThreads) {
        checkMatrices(firstMatrix, secondMatrix);
        if (numberOfThreads < 1) {
            throw new IllegalArgumentException("Wrong number of threads");
        }

        int rows = firstMatrix.length;
        int columns = secondMatrix[0].length;
        double[][] result = new double[rows][columns];

        numberOfThreads = Math.min(numberOfThreads, rows);
        Thread[] threads = new Thread[numberOfThreads];

        for (int i = 0; i < numberOfThreads; i++) {
            int startRow = i * rows / numberOfThreads;
            int endRow = (i + 1) * rows / numberOfThreads;

            threads[i] = new Thread(() ->
                    multiplyRows(firstMatrix, secondMatrix, result, startRow, endRow));
            threads[i].start();
        }

        // Wait until every thread has finished its part of the result.
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Multiplication interrupted", e);
            }
        }

        return result;
    }

    // Same i-k-j loop order as in assignment 1, without timing/printing.
    private static void multiplyRows(double[][] a, double[][] b, double[][] result,
                                     int startRow, int endRow) {

        for (int i = startRow; i < endRow; i++) {
            for (int k = 0; k < a[0].length; k++) {
                for (int j = 0; j < b[0].length; j++) {
                    result[i][j] += a[i][k] * b[k][j];
                }
            }
        }
    }

    public static double[][] multiplySequential(double[][] a, double[][] b) {
        checkMatrices(a, b);

        double[][] result = new double[a.length][b[0].length];
        multiplyRows(a, b, result, 0, a.length);

        return result;
    }

    private static void checkMatrices(double[][] a, double[][] b) {
        if (a == null || b == null || a.length == 0 || b.length == 0
                || a[0] == null || b[0] == null
                || a[0].length != b.length || b[0].length == 0) {
            throw new IllegalArgumentException("Wrong sizes of matrices");
        }

        for (double[] row : a) {
            if (row == null || row.length != a[0].length) {
                throw new IllegalArgumentException("First matrix must be rectangular");
            }
        }

        for (double[] row : b) {
            if (row == null || row.length != b[0].length) {
                throw new IllegalArgumentException("Second matrix must be rectangular");
            }
        }
    }

    public static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }

    public static void main(String[] args) {
        int size = 1000;
        int repetitions = 3;
        int maxThreads = Runtime.getRuntime().availableProcessors();

        if (size < 1 || repetitions < 1 || maxThreads < 1) {
            throw new IllegalArgumentException("Invalid benchmark settings");
        }

        double[][] smallA = {{1, 2, 3}, {4, 5, 6}};
        double[][] smallB = {{7, 8}, {9, 10}, {11, 12}};

        System.out.println("Small example:");
        System.out.println(Arrays.deepToString(multiplyParallel(smallA, smallB)));

        Random random = new Random(42);
        double[][] a = randomMatrix(size, random);
        double[][] b = randomMatrix(size, random);

        // Warm up the JVM before measuring.
        multiplySequential(a, b);
        double[][] expected = multiplySequential(a, b);

        double sequentialTime = 0;
        for (int i = 0; i < repetitions; i++) {
            long start = System.nanoTime();
            double[][] result = multiplySequential(a, b);
            long finish = System.nanoTime();

            sequentialTime += (finish - start) / 1_000_000.0;

            if (!Arrays.deepEquals(result, expected)) {
                throw new IllegalStateException("Wrong result");
            }
        }
        sequentialTime /= repetitions;

        System.out.println("\nMatrix size: " + size + " x " + size);
        System.out.println("Available processors: " + Runtime.getRuntime().availableProcessors());
        System.out.printf("Sequential: %.2f ms%n", sequentialTime);

        double bestTime = Double.POSITIVE_INFINITY;
        int bestThreads = 1;

        maxThreads = Math.min(maxThreads, size);

        for (int threads = 1; threads <= maxThreads; threads++) {
            // Warm up this parallel configuration.
            double[][] warmUp = multiplyParallel(a, b, threads);
            if (!Arrays.deepEquals(warmUp, expected)) {
                throw new IllegalStateException("Wrong result");
            }

            double time = 0;
            for (int i = 0; i < repetitions; i++) {
                long start = System.nanoTime();
                double[][] result = multiplyParallel(a, b, threads);
                long finish = System.nanoTime();

                time += (finish - start) / 1_000_000.0;

                if (!Arrays.deepEquals(result, expected)) {
                    throw new IllegalStateException("Wrong result");
                }
            }

            time /= repetitions;

            System.out.printf("%2d threads: %.2f ms%n", threads, time);

            if (time < bestTime) {
                bestTime = time;
                bestThreads = threads;
            }
        }

        threadCount = bestThreads;
        System.out.println("\nBest number of threads: " + bestThreads);
        System.out.printf("Best parallel time: %.2f ms%n", bestTime);
        System.out.printf("Speedup: %.2fx%n", sequentialTime / bestTime);
        System.out.println("All results are equal.");
    }
}
