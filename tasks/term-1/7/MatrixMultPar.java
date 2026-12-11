import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, Runtime.getRuntime().availableProcessors());
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int innerSize = columnCount(firstMatrix);
        int columns = columnCount(secondMatrix);
        if (innerSize != secondMatrix.length) {
            throw new IllegalArgumentException("Incompatible matrix dimensions.");
        }
        if (threads < 1) {
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int workers = Math.min(threads, rows);
        double[][] result = new double[rows][columns];
        if (workers == 1) {
            multiplyRows(firstMatrix, secondMatrix, result, 0, rows);
            return result;
        }

        ExecutorService executor = Executors.newFixedThreadPool(workers);
        try {
            List<Callable<Void>> jobs = new ArrayList<>(workers);
            for (int worker = 0; worker < workers; worker++) {
                int from = (int) ((long) worker * rows / workers);
                int to = (int) ((long) (worker + 1) * rows / workers);
                jobs.add(() -> {
                    multiplyRows(firstMatrix, secondMatrix, result, from, to);
                    return null;
                });
            }
            for (Future<Void> job : executor.invokeAll(jobs)) {
                job.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication was interrupted.", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A matrix worker failed.", e.getCause());
        } finally {
            executor.shutdownNow();
        }
        return result;
    }

    private static int columnCount(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Matrices must have at least one row and one column.");
        }
        int columns = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != columns) {
                throw new IllegalArgumentException("Matrices must be rectangular.");
            }
        }
        return columns;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result, int from, int to) {
        for (int i = from; i < to; i++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("Matrix multiplication was interrupted.");
            }
            double[] firstRow = first[i];
            double[] resultRow = result[i];
            for (int k = 0; k < second.length; k++) {
                double value = firstRow[k];
                double[] secondRow = second[k];
                for (int j = 0; j < resultRow.length; j++) {
                    resultRow[j] += value * secondRow[j];
                }
            }
        }
    }
}
