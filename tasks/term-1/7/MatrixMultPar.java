import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class MatrixMultPar {

	private static final int DEFAULT_THREADS = 6;

    public static double[][] multiplyParallel(
        double[][] firstMatrix,
        double[][] secondMatrix) {

		return multiplyParallel(
				firstMatrix,
				secondMatrix,
				DEFAULT_THREADS
		);
	}

    public static double[][] multiplyParallel(
            double[][] firstMatrix,
            double[][] secondMatrix,
            int threadCount) {

        int m = checkMatrix(firstMatrix);
        int p = checkMatrix(secondMatrix);
        int n = firstMatrix.length;

        if (m != secondMatrix.length) {
            throw new IllegalArgumentException(
                    "Matrix dimensions do not match"
            );
        }

        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive"
            );
        }

        double[][] result = new double[n][p];

        int workers = Math.min(threadCount, n);

        ExecutorService executor =
                Executors.newFixedThreadPool(workers);

        List<Callable<Void>> tasks = new ArrayList<>();

        int rowsPerWorker = n / workers;
        int remainder = n % workers;
        int startRow = 0;

        for (int t = 0; t < workers; t++) {

            int rows = rowsPerWorker;

            if (t < remainder) {
                rows++;
            }

            final int from = startRow;
            final int to = startRow + rows;

            tasks.add(() -> {
                for (int i = from; i < to; i++) {
                    for (int k = 0; k < m; k++) {

                        double a = firstMatrix[i][k];

                        for (int j = 0; j < p; j++) {
                            result[i][j] +=
                                    a * secondMatrix[k][j];
                        }
                    }
                }

                return null;
            });

            startRow = to;
        }

        try {
            List<Future<Void>> futures =
                    executor.invokeAll(tasks);

            for (Future<Void> future : futures) {
                future.get();
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Multiplication interrupted", e
            );

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "Worker execution failed", e.getCause()
            );

        } finally {
            executor.shutdownNow();
        }

        return result;
    }

    private static int checkMatrix(double[][] matrix) {

        if (matrix == null || matrix.length == 0
                || matrix[0] == null
                || matrix[0].length == 0) {

            throw new IllegalArgumentException(
                    "Matrix must not be empty"
            );
        }

        int columns = matrix[0].length;

        for (double[] row : matrix) {
            if (row == null || row.length != columns) {
                throw new IllegalArgumentException(
                        "Matrix must be rectangular"
                );
            }
        }

        return columns;
    }
}