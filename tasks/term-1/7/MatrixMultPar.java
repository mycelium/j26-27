import java.util.Arrays;

public class MatrixMultPar {
    private static final int THREADS = Runtime.getRuntime().availableProcessors();

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, THREADS);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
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
                    double[] row = result[i];
                    for (int k = 0; k < secondMatrix.length; k++) {
                        double value = firstMatrix[i][k];
                        double[] bRow = secondMatrix[k];
                        for (int j = 0; j < cols; j++) {
                            row[j] += value * bRow[j];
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

    public static void main(String[] args) {
        double[][] a = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
        double[][] b = {{1, 2}, {3, 4}, {5, 6}};
        System.out.println(Arrays.deepToString(multiplyParallel(a, b, 3)));
    }
}
