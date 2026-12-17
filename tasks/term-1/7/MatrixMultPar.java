
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.Random;

public class MatrixMultPar {

    public static double[][] multiplyParallel(
            double[][] firstMatrix, double[][] secondMatrix) {

        return multiplyParallel(
                firstMatrix,
                secondMatrix,
                Runtime.getRuntime().availableProcessors()
        );
    }

    public static double[][] multiplyParallel(
            double[][] firstMatrix,
            double[][] secondMatrix,
            int threadCount) {

        checkMatrices(firstMatrix, secondMatrix);

        if (threadCount <= 0) {
            throw new IllegalArgumentException(
                    "Number of threads must be greater than zero"
            );
        }

        double[][] transposed = transpose(secondMatrix);

        int rows = firstMatrix.length;
        int columns = secondMatrix[0].length;
        int commonSize = firstMatrix[0].length;

        double[][] result = new double[rows][columns];

        int actualThreads = Math.min(threadCount, rows);
        int rowsPerThread = (rows + actualThreads - 1) / actualThreads;

        ExecutorService executor =
                Executors.newFixedThreadPool(actualThreads);

        List<Callable<Void>> tasks = new ArrayList<>();

        for (int thread = 0; thread < actualThreads; thread++) {
            int startRow = thread * rowsPerThread;
            int endRow = Math.min(startRow + rowsPerThread, rows);

            if (startRow >= rows) {
                break;
            }

            tasks.add(() -> {
                for (int i = startRow; i < endRow; i++) {
                    for (int j = 0; j < columns; j++) {
                        double sum = 0;

                        for (int k = 0; k < commonSize; k++) {
                            sum += firstMatrix[i][k] * transposed[j][k];
                        }

                        result[i][j] = sum;
                    }
                }

                return null;
            });
        }

        try {
            List<Future<Void>> futures = executor.invokeAll(tasks);

            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Matrix multiplication was interrupted", e
            );
        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "Error during parallel matrix multiplication",
                    e.getCause()
            );
        } finally {
            executor.shutdown();
        }

        return result;
    }

    public static double[][] transpose(double[][] matrix) {
        int rows = matrix.length;
        int columns = matrix[0].length;

        double[][] result = new double[columns][rows];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                result[j][i] = matrix[i][j];
            }
        }

        return result;
    }

    private static void checkMatrices(
            double[][] firstMatrix, double[][] secondMatrix) {

        if (firstMatrix == null || secondMatrix == null) {
            throw new IllegalArgumentException(
                    "Matrices must not be null"
            );
        }

        if (firstMatrix.length == 0 || secondMatrix.length == 0) {
            throw new IllegalArgumentException(
                    "Matrices must not be empty"
            );
        }

        if (firstMatrix[0] == null || secondMatrix[0] == null) {
            throw new IllegalArgumentException(
                    "Matrix rows must not be null"
            );
        }

        int firstColumns = firstMatrix[0].length;
        int secondColumns = secondMatrix[0].length;

        if (firstColumns == 0 || secondColumns == 0) {
            throw new IllegalArgumentException(
                    "Matrices must have at least one column"
            );
        }

        for (double[] row : firstMatrix) {
            if (row == null || row.length != firstColumns) {
                throw new IllegalArgumentException(
                        "First matrix must be rectangular"
                );
            }
        }

        for (double[] row : secondMatrix) {
            if (row == null || row.length != secondColumns) {
                throw new IllegalArgumentException(
                        "Second matrix must be rectangular"
                );
            }
        }

        if (firstColumns != secondMatrix.length) {
            throw new IllegalArgumentException(
                    "Incompatible matrix dimensions"
            );
        }
    }

    public static double[][] generateMatrix(int rows, int columns) {
        if (rows <= 0 || columns <= 0) {
            throw new IllegalArgumentException(
                    "Matrix dimensions must be positive"
            );
        }

        double[][] matrix = new double[rows][columns];
        Random random = new Random(42);

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                matrix[i][j] = random.nextDouble() * 10;
            }
        }

        return matrix;
    }

    private static double measureParallel(
            double[][] first,
            double[][] second,
            int threads) {

        long start = System.nanoTime();

        multiplyParallel(first, second, threads);

        long end = System.nanoTime();

        return (end - start) / 1_000_000.0;
    }

    public static void main(String[] args) {
        int processors = Runtime.getRuntime().availableProcessors();

        int[] sizes = {400, 800, 1200};
        int[] threadCounts = {1, 2, 4, 8, 12, 16};

        System.out.println("Available processors: " + processors);

        for (int size : sizes) {
            System.out.println("\nMatrix size: " + size + " x " + size);

            double[][] first = generateMatrix(size, size);
            double[][] second = generateMatrix(size, size);

            System.out.println("\nThreads | Time (ms)");

            for (int threads : threadCounts) {
                if (threads > processors || threads > size) {
                    continue;
                }

                measureParallel(first, second, threads);

                double parallelTime = measureParallel(
                        first, second, threads
                );

                System.out.printf(
                        "%7d | %9.3f%n",
                        threads,
                        parallelTime
                );
            }
        }
    }
}
