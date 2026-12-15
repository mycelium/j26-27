import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MatrixMultPar {
    private static final int OPTIMAL_THREADS = 20; 
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallelWithThreads(firstMatrix, secondMatrix, OPTIMAL_THREADS);
    }

    public static double[][] multiplyParallelWithThreads(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
        validateMatrices(firstMatrix, secondMatrix);
        if (threadCount <= 0) {
            throw new IllegalArgumentException();
        }

        int rows1 = firstMatrix.length;
        int cols1 = firstMatrix[0].length;
        int cols2 = secondMatrix[0].length;

        double[][] result = new double[rows1][cols2];
        int threads = Math.min(threadCount, rows1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        int baseRows = rows1 / threads;
        int extraRows = rows1 % threads;
        int start = 0;

        for (int t = 0; t < threads; t++) {
            int from = start;
            int to = from + baseRows + (t < extraRows ? 1 : 0);
            start = to;

            executor.execute(() -> {
                for (int i = from; i < to; i++) {
                    double[] aRow = firstMatrix[i];
                    double[] resRow = result[i];
                    for (int k = 0; k < cols1; k++) {
                        double a = aRow[k];
                        double[] bRow = secondMatrix[k];
                        for (int j = 0; j < cols2; j++) {
                            resRow[j] += a * bRow[j];
                        }
                    }
                }
            });
        }

        executor.shutdown();
        try {
            executor.awaitTermination(1, TimeUnit.HOURS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }

        return result;
    }

    //старое1
    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        validateMatrices(firstMatrix, secondMatrix);

        int rows1 = firstMatrix.length;
        int rows2 = secondMatrix.length;
        int cols2 = secondMatrix[0].length;

        double[][] result = new double[rows1][cols2];
        for (int i = 0; i < rows1; i++) {
            for (int j = 0; j < cols2; j++) {
                for (int k = 0; k < rows2; k++) {
                    result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    //старое2
    public static double[][] multiplyOptimized(double[][] firstMatrix, double[][] secondMatrix) {
        validateMatrices(firstMatrix, secondMatrix);

        int rows1 = firstMatrix.length;
        int cols1 = firstMatrix[0].length;
        int cols2 = secondMatrix[0].length;

        double[][] result = new double[rows1][cols2];
        for (int i = 0; i < rows1; i++) {
            double[] aRow = firstMatrix[i];
            double[] resRow = result[i];
            for (int k = 0; k < cols1; k++) {
                double a = aRow[k];
                double[] bRow = secondMatrix[k];
                for (int j = 0; j < cols2; j++) {
                    resRow[j] += a * bRow[j];
                }
            }
        }
        return result;
    }

    private static void validateMatrices(double[][] firstMatrix, double[][] secondMatrix) {
        if (firstMatrix == null || secondMatrix == null) {
            throw new IllegalArgumentException();
        }
        int rows1 = firstMatrix.length;
        int rows2 = secondMatrix.length;
        if (rows1 <= 0 || rows2 <= 0) {
            throw new IllegalArgumentException();
        }
        int cols1 = firstMatrix[0].length;
        int cols2 = secondMatrix[0].length;
        if (rows2 != cols1 || cols1 <= 0 || cols2 <= 0) {
            throw new IllegalArgumentException();
        }
    }

    private static double[][] randomFillMatrix(int rows, int cols, long seed) {
        Random random = new Random(seed);
        double[][] matr = new double[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matr[i][j] = random.nextDouble() * 10;
            }
        }
        return matr;
    }

    private static boolean isEqual(double[][] a, double[][] b, double eps) {
        if (a.length != b.length || a[0].length != b[0].length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < a[0].length; j++) {
                if (Math.abs(a[i][j] - b[i][j]) > eps) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1500;
        int runs = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        int cores = Runtime.getRuntime().availableProcessors();

        System.out.println("Логических процессоров: " + cores);
        System.out.println("Матрицы " + size + "x" + size + ", прогонов: " + runs);

        double[][] m1 = randomFillMatrix(size, size, 42);
        double[][] m2 = randomFillMatrix(size, size, 1337);

        double[][] warm1 = randomFillMatrix(500, 500, 1);
        double[][] warm2 = randomFillMatrix(500, 500, 2);
        for (int i = 0; i < 10; i++) {
            multiplyOptimized(warm1, warm2);
            multiplyParallelWithThreads(warm1, warm2, 1);
            multiplyParallel(warm1, warm2);
        }

        long t0 = System.nanoTime();
        multiply(m1, m2);
        double timeSeq = (System.nanoTime() - t0) / 1e9;
        System.out.printf("Однопоточный (i-j-k): %.3f сек%n", timeSeq);

        double timeOpt = 0;
        double[][] resOpt = null;
        for (int r = 0; r < runs; r++) {
            t0 = System.nanoTime();
            resOpt = multiplyOptimized(m1, m2);
            timeOpt += (System.nanoTime() - t0) / 1e9;
        }
        timeOpt /= runs;
        System.out.printf("Однопоточный opt (i-k-j): %.3f сек%n", timeOpt);

        System.out.println("\nПодбор потоков:");
        int[] threadCounts = {1, 2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32, 40};
        int bestThreads = 1;
        double bestTime = Double.MAX_VALUE;

        for (int t : threadCounts) {
            double timePar = 0;
            double[][] resPar = null;
            for (int r = 0; r < runs; r++) {
                t0 = System.nanoTime();
                resPar = multiplyParallelWithThreads(m1, m2, t);
                timePar += (System.nanoTime() - t0) / 1e9;
            }
            timePar /= runs;

            boolean ok = isEqual(resOpt, resPar, 1e-7);
            System.out.printf("Потоков: %2d | Время: %.3f сек | Ускорение: %5.2fx | %s%n", t, timePar, timeOpt / timePar, ok ? "OK" : "FAIL");

            if (ok && timePar < bestTime) {
                bestTime = timePar;
                bestThreads = t;
            }
        }

        System.out.printf("%nЛучший вариант: %d потоков (%.3f сек, ускорение %.2fx к opt и %.2fx к seq)%n", bestThreads, bestTime, timeOpt / bestTime, timeSeq / bestTime);
    }
}
