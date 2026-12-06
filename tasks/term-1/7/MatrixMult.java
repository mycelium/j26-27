import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMult {

    private static volatile int threads = Runtime.getRuntime().availableProcessors();

    public static void setThreads(int n) {
        threads = n;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int rowsA = firstMatrix.length;
        int colsA = firstMatrix[0].length;
        int rowsB = secondMatrix.length;
        int colsB = secondMatrix[0].length;
        if (colsA != rowsB) {
            throw new IllegalArgumentException("Number of columns in the first matrix must be equal to the number of rows in the second matrix.");
        }
        double[][] result = new double[rowsA][colsB];
        int nThreads = Math.min(threads, rowsA);
        int chunkSize = (rowsA + nThreads - 1) / nThreads;
        ExecutorService pool = Executors.newFixedThreadPool(nThreads);
        List<Future<?>> futures = new ArrayList<>(nThreads);
        try {
            for (int t = 0; t < nThreads; t++) {
                final int startRow = t * chunkSize;
                final int endRow = Math.min(startRow + chunkSize, rowsA);
                if (startRow >= endRow) break;
                futures.add(pool.submit(() -> {
                    for (int i = startRow; i < endRow; i++) {
                        double[] rowA = firstMatrix[i];
                        double[] rowR = result[i];
                        for (int j = 0; j < colsB; j++) {
                            double sum = 0.0;
                            for (int k = 0; k < colsA; k++) {
                                sum += rowA[k] * secondMatrix[k][j];
                            }
                            rowR[j] = sum;
                        }
                    }
                }));
            }
            for (Future<?> f : futures) {
                try {
                    f.get();
                }
                catch (Exception e) {
                    throw new RuntimeException("Worker failed", e);
                }
            }
        } finally {
            pool.shutdown();
        }
        return result;
    }

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        int rowsA = firstMatrix.length, colsA = firstMatrix[0].length;
        int rowsB = secondMatrix.length, colsB = secondMatrix[0].length;
        if (colsA != rowsB) {
            throw new IllegalArgumentException("Number of columns in the first matrix must be equal to the number of rows in the second matrix.");
        }
        double[][] result = new double[rowsA][colsB];
        for (int i = 0; i < rowsA; i++) {
            for (int j = 0; j < colsB; j++) {
                double sum = 0.0;
                for (int k = 0; k < colsA; k++)
                    sum += firstMatrix[i][k] * secondMatrix[k][j];
                result[i][j] = sum;
            }
        }
        return result;
    }

    private static boolean equal(double[][] a, double[][] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            if (a[i].length != b[i].length) return false;
            for (int j = 0; j < a[i].length; j++) {
                if (Math.abs(a[i][j] - b[i][j]) > 1e-9) return false;
            }
        }
        return true;
    }

    public static void main(String[] args) {
        int n = 1000;
        double[][] matrixA = new double[n][n];
        double[][] matrixB = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                matrixA[i][j] = (i + j) % 10;
                matrixB[i][j] = 10 - matrixA[i][j];
            }
        }
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("Matrix size: " + n + "x" + n);
        System.out.println("Available processors: " + cores);
        System.out.println("\nWarming up...");
        for (int w = 0; w < 3; w++) {
            multiply(matrixA, matrixB);
            setThreads(1);
            multiplyParallel(matrixA, matrixB);
            setThreads(cores);
            multiplyParallel(matrixA, matrixB);
        }
        System.out.println("Warm-up done.\n");
        System.out.println("Sequential multiply:");
        double[][] reference = null;
        for (int r = 0; r < 3; r++) {
            long t0 = System.nanoTime();
            double[][] res = multiply(matrixA, matrixB);
            long t1 = System.nanoTime();
            if (r == 0) reference = res;
            System.out.printf("run %d: %.3f s\n", r + 1, (t1 - t0) / 1e9);
        }
        for (int th = 1; th <= cores; th++) {
            setThreads(th);
            System.out.println("\nParallel (threads = " + th + ") multiply:");
            for (int r = 0; r < 3; r++) {
                long t0 = System.nanoTime();
                double[][] res = multiplyParallel(matrixA, matrixB);
                long t1 = System.nanoTime();
                boolean ok = equal(reference, res);
                System.out.printf("run %d: %.3f s [%s]\n", r + 1, (t1 - t0) / 1e9, ok ? "OK" : "MISMATCH");
            }
        }
    }
}