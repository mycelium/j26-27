import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.function.Supplier;

public class MatrixMultPar {

    private static final int DEFAULT_MATRIX_SIZE = 1024;
    private static final int PREFERRED_THREAD_COUNT = 9;
    private static final int WARMUP_RUNS = 3;
    private static final int MEASURED_RUNS = 7;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int threads = Math.min(PREFERRED_THREAD_COUNT, Runtime.getRuntime().availableProcessors());
        return multiplyParallel(firstMatrix, secondMatrix, threads);
    }

    private static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int rows = firstMatrix.length;
        if (rows == 0) {
            return new double[0][0];
        }

        int shared = firstMatrix[0].length;
        if (secondMatrix.length != shared) {
            throw new IllegalArgumentException("Incompatible matrix dimensions");
        }
        if (shared == 0) {
            return new double[rows][0];
        }

        int columns = secondMatrix[0].length;
        double[][] result = new double[rows][columns];
        if (columns == 0) {
            return result;
        }

        int workers = Math.min(threads, rows);
        List<ForkJoinTask<?>> tasks = new ArrayList<>(workers);
        int rowsPerWorker = rows / workers;
        int remainder = rows % workers;
        int nextRow = 0;
        for (int worker = 0; worker < workers; worker++) {
            int from = nextRow;
            int to = from + rowsPerWorker + (worker < remainder ? 1 : 0);
            tasks.add(ForkJoinTask.adapt(() -> multiplyRows(firstMatrix, secondMatrix, result, from, to)));
            nextRow = to;
        }

        ForkJoinPool pool = new ForkJoinPool(workers);
        try {
            pool.submit(() -> ForkJoinTask.invokeAll(tasks)).join();
        } finally {
            pool.shutdown();
        }
        return result;
    }

    private static void multiplyRows(double[][] firstMatrix, double[][] secondMatrix, double[][] result,
                                     int from, int to) {
        for (int i = from; i < to; i++) {
            double[] firstRow = firstMatrix[i];
            double[] resultRow = result[i];

            for (int k = 0; k < secondMatrix.length; k++) {
                double value = firstRow[k];
                double[] secondRow = secondMatrix[k];

                for (int j = 0; j < resultRow.length; j++) {
                    resultRow[j] += value * secondRow[j];
                }
            }
        }
    }

    public static void main(String[] args) {
        int size = args.length == 0 ? DEFAULT_MATRIX_SIZE : Integer.parseInt(args[0]);
        benchmark(size);
    }

    private static void benchmark(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Matrix size must be positive");
        }

        Random random = new Random(7);
        double[][] firstMatrix = createMatrix(size, random);
        double[][] secondMatrix = createMatrix(size, random);
        double[][] expected = new double[size][size];
        multiplyRows(firstMatrix, secondMatrix, expected, 0, size);
        int processors = Runtime.getRuntime().availableProcessors();
        int maxThreads = Math.min(size, processors);

        System.out.printf("Matrices: %d x %d. Logical processors available to JVM: %d%n", size, size, processors);

        int bestThreads = 1;
        double bestMs = Double.POSITIVE_INFINITY;
        for (int threads = 1; threads <= maxThreads; threads++) {
            int threadCount = threads;
            Supplier<double[][]> parallel = () -> multiplyParallel(firstMatrix, secondMatrix, threadCount);
            double parallelMs = medianMillis(parallel, expected);
            System.out.printf("Lab 7 (%2d workers): %8.3f ms%n", threads, parallelMs);
            if (parallelMs < bestMs) {
                bestThreads = threads;
                bestMs = parallelMs;
            }
        }
        System.out.printf("Fastest measured configuration: %d workers, %.3f ms%n", bestThreads, bestMs);
    }

    private static double medianMillis(Supplier<double[][]> multiplication, double[][] expected) {
        long[] samples = new long[MEASURED_RUNS];
        for (int run = -WARMUP_RUNS; run < samples.length; run++) {
            long start = System.nanoTime();
            double[][] result = multiplication.get();
            long elapsed = System.nanoTime() - start;

            if (!Arrays.deepEquals(result, expected)) {
                throw new IllegalStateException("Multiplication result differs from the reference result");
            }
            if (run >= 0) {
                samples[run] = elapsed;
            }
        }
        Arrays.sort(samples);
        return samples[samples.length / 2] / 1_000_000.0;
    }

    private static double[][] createMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int j = 0; j < row.length; j++) {
                row[j] = 2 * random.nextDouble() - 1;
            }
        }
        return matrix;
    }
}
