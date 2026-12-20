import java.util.Arrays;
import java.util.Random;

public class MatrixMultPar {
    private static int threadCount = 15;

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

        double[][] expected = multiplyCached(a, b);
        double single = measure(a, b, expected, false);
        int cores = Runtime.getRuntime().availableProcessors();
        int bestThreads = 1;
        double bestTime = Double.POSITIVE_INFINITY;

        System.out.printf("Size: %d x %d%n", size, size);
        System.out.println("Logical processors: " + cores);
        System.out.printf("Sequential: %.2f ms%n", single);

        for (int t = 1; t <= Math.min(cores, size); t++) {
            threadCount = t;
            double time = measure(a, b, expected, true);
            System.out.printf("%d threads: %.2f ms, speedup: %.2fx%n", t, time, single / time);

            if (time < bestTime) {
                bestTime = time;
                bestThreads = t;
            }
        }

        System.out.printf("Best: %d threads, %.2f ms, speedup: %.2fx%n", bestThreads, bestTime, single / bestTime);
    }

    private static double measure(double[][] a, double[][] b, double[][] expected, boolean parallel) {
        double total = 0;
        for (int run = 0; run < 6; run++) {
            long start = System.nanoTime();
            double[][] result = parallel ? multiplyParallel(a, b) : multiplyCached(a, b);
            long elapsed = System.nanoTime() - start;

            if (!Arrays.deepEquals(expected, result)) {
                throw new IllegalStateException("Results differ");
            }
            if (run > 0) {
                total += elapsed / 1e6;
            }
        }
        return total / 5;
    }
}
