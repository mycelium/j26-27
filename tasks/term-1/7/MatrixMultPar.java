
import java.util.Arrays;
import java.util.Random;
import java.util.function.Supplier;

public class MatrixMultPar {

    private static final int DEFAULT_THREADS =
            Runtime.getRuntime().availableProcessors();

    public static double[][] multiplyParallel(
            double[][] firstMatrix, double[][] secondMatrix) {

        return multiplyParallel(
                firstMatrix, secondMatrix, DEFAULT_THREADS);
    }

    private static double[][] multiplyParallel(
            double[][] firstMatrix,
            double[][] secondMatrix,
            int threadCount) {

        validateMatrices(firstMatrix, secondMatrix);

        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive");
        }

        int rows = firstMatrix.length;
        int strlen = firstMatrix[0].length;
        int cols = secondMatrix[0].length;

        int threads = Math.min(threadCount, rows);

        double[][] result = new double[rows][cols];
        Thread[] workers = new Thread[threads];

        // Создание и запуск потоков
        for (int t = 0; t < threads; t++) {

            int from = (int) ((long) t * rows / threads);
            int to = (int) ((long) (t + 1) * rows / threads);

            workers[t] = new Thread(() -> {

                for (int i = from; i < to; i++) {
                    for (int k = 0; k < strlen; k++) {
                        for (int j = 0; j < cols; j++) {
                            result[i][j] +=
                                    firstMatrix[i][k]
                                    * secondMatrix[k][j];
                        }
                    }
                }
            });

            workers[t].start();
        }

        try {
            for (Thread worker : workers) {
                worker.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Matrix multiplication interrupted", e);
        }

        return result;
    }
    private static void validateMatrices(
            double[][] firstMatrix, double[][] secondMatrix) {

        if (firstMatrix == null || secondMatrix == null
                || firstMatrix.length == 0
                || secondMatrix.length == 0
                || firstMatrix[0] == null
                || secondMatrix[0] == null) {

            throw new IllegalArgumentException(
                    "Matrix cannot be empty");
        }

        int firstCols = firstMatrix[0].length;
        int secondCols = secondMatrix[0].length;

        if (firstCols == 0 || secondCols == 0) {
            throw new IllegalArgumentException(
                    "Matrix must contain columns");
        }

        for (double[] row : firstMatrix) {
            if (row == null || row.length != firstCols) {
                throw new IllegalArgumentException(
                        "Invalid first matrix row");
            }
        }

        for (double[] row : secondMatrix) {
            if (row == null || row.length != secondCols) {
                throw new IllegalArgumentException(
                        "Invalid second matrix row");
            }
        }

        if (firstCols != secondMatrix.length) {
            throw new IllegalArgumentException(
                    "Incompatible matrix dimensions");
        }
    }
    private static double[][] randomMatrix(
            int rows, int cols, Random random) {

        double[][] matrix = new double[rows][cols];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }
    private static double measure(
            Supplier<double[][]> operation,
            double[][] expected) {
        if (!Arrays.deepEquals(expected, operation.get())) {
            throw new IllegalStateException(
                    "Incorrect multiplication");
        }

        double[] times = new double[3];

        for (int i = 0; i < times.length; i++) {

            long start = System.nanoTime();

            double[][] result = operation.get();

            long end = System.nanoTime();

            times[i] = (end - start) / 1_000_000.0;

            if (!Arrays.deepEquals(expected, result)) {
                throw new IllegalStateException(
                        "Incorrect multiplication");
            }
        }

        Arrays.sort(times);

        return times[times.length / 2];
    }

    public static void main(String[] args) {

        if (args.length != 0 && args.length != 3) {
            System.out.println(
                    "Usage: java MatrixMultPar [rows innerSize cols]");
            return;
        }

        int rows = args.length == 3
                ? Integer.parseInt(args[0]) : 1000;

        int strlen = args.length == 3
                ? Integer.parseInt(args[1]) : 1000;

        int cols = args.length == 3
                ? Integer.parseInt(args[2]) : 1000;

        if (rows < 1 || strlen < 1 || cols < 1) {
            throw new IllegalArgumentException(
                    "Matrix dimensions must be positive");
        }


        double[][] testA = {
                {1, 2, 3, 4},
                {5, 6, 7, 8}
        };

        double[][] testB = {
                {1, 2, 3},
                {4, 5, 6},
                {7, 8, 9},
                {10, 11, 12}
        };

        double[][] testExpected = {
                {70, 80, 90},
                {158, 184, 210}
        };

        if (!Arrays.deepEquals(
                testExpected, multiplyParallel(testA, testB))) {

            throw new IllegalStateException("Test failed");
        }

        System.out.println("Correctness test: passed");

        Random random = new Random(37);

        double[][] firstMatrix =
                randomMatrix(rows, strlen, random);

        double[][] secondMatrix =
                randomMatrix(strlen, cols, random);


        double[][] expected =
                MatrixMult.multiply(firstMatrix, secondMatrix);

        double standard = measure(
                () -> MatrixMult.multiply(
                        firstMatrix, secondMatrix),
                expected);

        double optimized = measure(
                () -> MatrixMult.multiplyOptimized(
                        firstMatrix, secondMatrix),
                expected);

        int processors =
                Runtime.getRuntime().availableProcessors();

        System.out.printf(
                "Matrix size: %dx%d * %dx%d%n",
                rows, strlen, strlen, cols);

        System.out.println(
                "Logical processors: " + processors);

        System.out.printf(
                "Standard: %.3f ms%n", standard);

        System.out.printf(
                "Optimized: %.3f ms%n", optimized);

        int bestThreads = 1;
        double bestTime = Double.POSITIVE_INFINITY;


        for (int threads = 1;
             threads <= Math.min(processors, rows);
             threads++) {

            final int current = threads;

            double time = measure(
                    () -> multiplyParallel(
                            firstMatrix, secondMatrix, current),
                    expected);

            System.out.printf(
                    "Threads: %d, time: %.3f ms, speedup: %.2f%n",
                    current, time, optimized / time);

            if (time < bestTime) {
                bestTime = time;
                bestThreads = current;
            }
        }

        System.out.println(
                "Best thread count: " + bestThreads);

        System.out.printf(
                "Best parallel time: %.3f ms%n", bestTime);

        System.out.printf(
                "Speedup vs standard: %.2f%n",
                standard / bestTime);

        System.out.printf(
                "Speedup vs optimized: %.2f%n",
                optimized / bestTime);
    }
}

