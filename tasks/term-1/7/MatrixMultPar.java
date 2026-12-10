import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class MatrixMultPar {
    private static final int DEFAULT_THREAD_COUNT =
            Math.max(1, Math.min(Runtime.getRuntime().availableProcessors(), 16));

    private MatrixMultPar() { }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, DEFAULT_THREAD_COUNT);
    }

    public static double[][] multiplyParallel(
            double[][] firstMatrix,
            double[][] secondMatrix,
            int threadCount
    ) {
        validateMultiplication(firstMatrix, secondMatrix);
        if (threadCount <= 0) {
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int sharedDimension = firstMatrix[0].length;
        int columns = secondMatrix[0].length;
        int workers = Math.min(threadCount, rows);
        int rowsPerTask = (rows + workers - 1) / workers;
        double[][] result = new double[rows][columns];
        List<Callable<Void>> tasks = new ArrayList<>();

        for (int firstRow = 0; firstRow < rows; firstRow += rowsPerTask) {
            int start = firstRow;
            int end = Math.min(firstRow + rowsPerTask, rows);
            tasks.add(() -> {
                for (int i = start; i < end; i++) {
                    for (int k = 0; k < sharedDimension; k++) {
                        double value = firstMatrix[i][k];
                        for (int j = 0; j < columns; j++) {
                            result[i][j] += value * secondMatrix[k][j];
                        }
                    }
                }
                return null;
            });
        }

        ExecutorService executor = Executors.newFixedThreadPool(workers);
        try {
            List<Future<Void>> futures = executor.invokeAll(tasks);
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication was interrupted.", exception);
        } catch (ExecutionException exception) {
            throw new IllegalStateException("A matrix multiplication task failed.", exception.getCause());
        } finally {
            executor.shutdownNow();
        }

        return result;
    }

    public static double[][] multiplySequential(double[][] firstMatrix, double[][] secondMatrix) {
        validateMultiplication(firstMatrix, secondMatrix);

        int rows = firstMatrix.length;
        int sharedDimension = firstMatrix[0].length;
        int columns = secondMatrix[0].length;
        double[][] result = new double[rows][columns];

        for (int i = 0; i < rows; i++) {
            for (int k = 0; k < sharedDimension; k++) {
                double value = firstMatrix[i][k];
                for (int j = 0; j < columns; j++) {
                    result[i][j] += value * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    private static void validateMultiplication(double[][] firstMatrix, double[][] secondMatrix) {
        validateMatrix(firstMatrix, "First matrix");
        validateMatrix(secondMatrix, "Second matrix");
        if (firstMatrix[0].length != secondMatrix.length) {
            throw new IllegalArgumentException(
                    "Columns of the first matrix must match rows of the second matrix."
            );
        }
    }

    private static void validateMatrix(double[][] matrix, String name) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException(name + " must be non-empty.");
        }

        int columns = matrix[0].length;
        if (Arrays.stream(matrix).anyMatch(row -> row == null || row.length != columns)) {
            throw new IllegalArgumentException(name + " must be rectangular.");
        }
    }

    private static boolean matricesAreEqual(double[][] first, double[][] second) {
        if (first.length != second.length) {
            return false;
        }
        for (int i = 0; i < first.length; i++) {
            if (!Arrays.equals(first[i], second[i])) {
                return false;
            }
        }
        return true;
    }

    private static double[][] createMatrix(int rows, int columns, int seed) {
        double[][] matrix = new double[rows][columns];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                matrix[i][j] = (i * seed + j) % 10;
            }
        }
        return matrix;
    }

    private static long measureSequential(double[][] first, double[][] second, int repetitions) {
        long elapsed = 0;
        for (int run = 0; run < repetitions; run++) {
            long start = System.nanoTime();
            multiplySequential(first, second);
            elapsed += System.nanoTime() - start;
        }
        return elapsed / repetitions;
    }

    private static long measureParallel(
            double[][] first,
            double[][] second,
            int threadCount,
            int repetitions
    ) {
        long elapsed = 0;
        for (int run = 0; run < repetitions; run++) {
            long start = System.nanoTime();
            multiplyParallel(first, second, threadCount);
            elapsed += System.nanoTime() - start;
        }
        return elapsed / repetitions;
    }

    private static String formatMillis(long nanoseconds) {
        return String.format("%.2f ms", nanoseconds / 1_000_000.0);
    }

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 700;
        int repetitions = args.length > 1 ? Integer.parseInt(args[1]) : 4;
        if (size <= 0 || repetitions <= 0) {
            throw new IllegalArgumentException("Size and repetitions must be positive.");
        }

        double[][] first = createMatrix(size, size, 1);
        double[][] second = createMatrix(size, size, 2);
        int maxThreads = Math.max(1, Math.min(Runtime.getRuntime().availableProcessors(), 16));
        int[] candidates = Arrays.stream(new int[] {1, 2, 4, maxThreads})
                .filter(threads -> threads <= maxThreads)
                .distinct()
                .toArray();

        multiplySequential(first, second);
        for (int threads : candidates) {
            multiplyParallel(first, second, threads);
        }

        long sequentialTime = measureSequential(first, second, repetitions);
        System.out.println("Matrix size: " + size + " x " + size);
        System.out.println("Sequential i-k-j: " + formatMillis(sequentialTime));

        long bestTime = Long.MAX_VALUE;
        int bestThreadCount = 1;
        double[][] sequentialResult = multiplySequential(first, second);
        for (int threads : candidates) {
            long parallelTime = measureParallel(first, second, threads, repetitions);
            double[][] parallelResult = multiplyParallel(first, second, threads);
            boolean equal = matricesAreEqual(sequentialResult, parallelResult);
            System.out.printf(
                    "%d threads: %s, equal results: %s%n",
                    threads,
                    formatMillis(parallelTime),
                    equal
            );
            if (!equal) {
                throw new IllegalStateException("Parallel result differs from sequential result.");
            }
            if (parallelTime < bestTime) {
                bestTime = parallelTime;
                bestThreadCount = threads;
            }
        }
        System.out.println("Best tested thread count: " + bestThreadCount);
    }
}
