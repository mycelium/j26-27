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
        int size = 1000;
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("Доступно логических ядер (потоков): " + cores);
        System.out.println("Генерация матриц " + size + "x" + size + "...");

        double[][] a = generateMatrix(size, size);
        double[][] b = generateMatrix(size, size);

        long startSingle = System.nanoTime();
        double[][] resSingle = multiplySingle(a, b);
        long timeSingleMs = (System.nanoTime() - startSingle) / 1_000_000;
        System.out.println("Однопоточно (Lab 1): " + timeSingleMs + " мс");

        int[] threadCounts = {1, 2, 4, 8, 12, 16};
        for (int threads : threadCounts) {
            long start = System.nanoTime();
            double[][] resPar = multiplyParallel(a, b, threads);
            long timeMs = (System.nanoTime() - start) / 1_000_000;

            boolean isEqual = matricesEqual(resSingle, resPar);
            System.out.printf("Потоков: %2d | Время: %4d мс | Ускорение: %.2fx | Совпадает: %b%n",
                    threads, timeMs, (double) timeSingleMs / timeMs, isEqual);
        }
    }
    
    private static double[][] generateMatrix(int rows, int cols) {
        Random rand = new Random(42);
        double[][] matrix = new double[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = rand.nextDouble();
            }
        }
        return matrix;
    }
    
     private static boolean matricesEqual(double[][] m1, double[][] m2) {
        for (int i = 0; i < m1.length; i++) {
            for (int j = 0; j < m1[0].length; j++) {
                if (Math.abs(m1[i][j] - m2[i][j]) > 1e-6) return false;
            }
        }
        return true;
    }

}
