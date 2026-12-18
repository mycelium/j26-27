import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class MatrixMultPar{
public static double[][] multiplySingle(double[][] firstMatrix, double[][] secondMatrix) {
        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        int common = secondMatrix.length;
        double[][] result = new double[rows][cols];

        for (int i = 0; i < rows; i++) {
            for (int k = 0; k < common; k++) {
                double a = firstMatrix[i][k];
                for (int j = 0; j < cols; j++) {
                    result[i][j] += a * secondMatrix[k][j];
                }
            }
        }
        return result;
    }
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        int common = secondMatrix.length;
        double[][] result = new double[rows][cols];

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<Callable<Void>> tasks = new ArrayList<>();

        int chunkSize = Math.max(1, (rows + threads - 1) / threads);
        for (int start = 0; start < rows; start += chunkSize) {
            final int fromRow = start;
            final int toRow = Math.min(rows, start + chunkSize);

            tasks.add(() -> {
                for (int i = fromRow; i < toRow; i++) {
                    for (int k = 0; k < common; k++) {
                        double a = firstMatrix[i][k];
                        for (int j = 0; j < cols; j++) {
                            result[i][j] += a * secondMatrix[k][j];
                        }
                    }
                }
                return null;
            });
        }

        try {
            executor.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
        }

        return result;
    }
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int optimalThreads = Runtime.getRuntime().availableProcessors();
        return multiplyParallel(firstMatrix, secondMatrix, optimalThreads);
    }

    public static void main(String[] args) {
        double[][] a = {{1, 2}, {3, 4}};
        double[][] b = {{5, 6}, {7, 8}};
        double[][] c = multiplyParallel(a, b);
        System.out.println("Проверка 2x2: " + c[0][0] + " " + c[0][1] + " | " + c[1][0] + " " + c[1][1]);
    }
}
