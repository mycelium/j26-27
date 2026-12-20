import java.util.Arrays;
import java.util.Random;

public class MatrixMultPar {
    private static int threadCount = Runtime.getRuntime().availableProcessors();

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        int count = Math.min(threadCount, rows);
        double[][] result = new double[rows][cols];
        Thread[] threads = new Thread[count];

        for (int t = 0; t < count; t++) {
            int start = t * rows / count;
            int end = (t + 1) * rows / count;
            threads[t] = new Thread(() -> {
                for (int i = start; i < end; i++) {
                    for (int k = 0; k < secondMatrix.length; k++) {
                        double cachedElement = firstMatrix[i][k];
                        for (int j = 0; j < cols; j++) {
                            result[i][j] += cachedElement * secondMatrix[k][j];
                        }
                    }
                }
            });
            threads[t].start();
        }

        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        return result;
    }

    public static double[][] multiplyCached(double[][] firstMatrix, double[][] secondMatrix) {
        int n = firstMatrix.length;
        int m = firstMatrix[0].length;
        int p = secondMatrix[0].length;

        double[][] result = new double[n][p];

        for (int i = 0; i < n; i++) {
            for (int k = 0; k < m; k++) {
                double cachedElement = firstMatrix[i][k];
                for (int j = 0; j < p; j++) {
                    result[i][j] += cachedElement * secondMatrix[k][j];
                }
            }
        }

        return result;
    }

    private static double[][] generateMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }
        return matrix;
    }

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        Random random = new Random(42);
        double[][] a = generateMatrix(size, random);
        double[][] b = generateMatrix(size, random);

        long start = System.nanoTime();
        double[][] expected = multiplyCached(a, b);
        double single = (System.nanoTime() - start) / 1e6;

        start = System.nanoTime();
        double[][] result = multiplyParallel(a, b);
        double parallel = (System.nanoTime() - start) / 1e6;

        System.out.printf("Sequenital: %.2f ms%n", single);
        System.out.printf("Parallel (%d thraeds): %.2f ms%n",
                Math.min(threadCount, size), parallel);
        System.out.println("Equal: " + Arrays.deepEquals(expected, result));
    }
}
