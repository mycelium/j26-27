import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, Runtime.getRuntime().availableProcessors());
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int firstColumns = columns(firstMatrix);
        int secondColumns = columns(secondMatrix);
        if (firstColumns != secondMatrix.length) {
            throw new IllegalArgumentException("First matrix columns must match second matrix rows.");
        }
        if (threads < 1) {
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int workers = Math.min(threads, rows);
        double[][] result = new double[rows][secondColumns];

        var pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<?>> jobs = new ArrayList<>();
            // each job writes to its own rows
            for (int i = 0; i < workers; i++) {
                int start = (int) ((long) i * rows / workers);
                int end = (int) ((long) (i + 1) * rows / workers);
                jobs.add(pool.submit(() -> multiplyRows(firstMatrix, secondMatrix, result, start, end)));
            }
            for (Future<?> job : jobs) {
                job.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication interrupted.", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Matrix multiplication failed.", e.getCause());
        } finally {
            pool.shutdownNow();
        }
        return result;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result, int start, int end) {
        for (int i = start; i < end && !Thread.currentThread().isInterrupted(); i++) {
            double[] firstRow = first[i];
            double[] resultRow = result[i];
            for (int k = 0; k < second.length; k++) {
                double value = firstRow[k];
                double[] secondRow = second[k];
                for (int j = 0; j < secondRow.length; j++) {
                    resultRow[j] += value * secondRow[j];
                }
            }
        }
    }

    private static int columns(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Matrix must not be empty.");
        }
        int width = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != width) {
                throw new IllegalArgumentException("Matrix rows must have the same length.");
            }
        }
        return width;
    }
}
