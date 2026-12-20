import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class MatrixMult {
    private static final int DEFAULT_THREADS = 7;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int available = Runtime.getRuntime().availableProcessors();
        return multiplyParallel(firstMatrix, secondMatrix, Math.min(DEFAULT_THREADS, available));
    }

    static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        if (threads < 1 || firstMatrix.length == 0 || secondMatrix.length == 0 || firstMatrix[0].length != secondMatrix.length) {
            throw new IllegalArgumentException("Проверьте размеры матриц и число потоков");
        }
        int rows = firstMatrix.length;
        int cols = secondMatrix[0].length;
        for (double[] row : firstMatrix) {
            if (row.length != secondMatrix.length) throw new IllegalArgumentException("Разная длина строк A");
        }
        for (double[] row : secondMatrix) {
            if (row.length != cols) throw new IllegalArgumentException("Разная длина строк B");
        }

        double[][] result = new double[rows][cols];
        int workers = Math.min(threads, rows);
        Thread[] tasks = new Thread[workers];
        for (int t = 0; t < workers; t++) {
            // Каждый поток записывает только строки от start до end (не включая end).
            int start = t * rows / workers;
            int end = (t + 1) * rows / workers;
            tasks[t] = new Thread(() -> {
                for (int i = start; i < end; i++) {
                    for (int k = 0; k < secondMatrix.length; k++) {
                        double a = firstMatrix[i][k];
                        for (int j = 0; j < cols; j++) {
                            result[i][j] += a * secondMatrix[k][j];
                        }
                    }
                }
            });
            tasks[t].start();
        }
        try {
            for (Thread task : tasks) task.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Ожидание потоков прервано", e);
        }
        return result;
    }

    // Однопоточный вариант multiply из лабы 1.
    public static double[][] multiplyOptimized(double[][] firstMatrix, double[][] secondMatrix) {
        int cols = secondMatrix[0].length;
        double[][] result = new double[firstMatrix.length][cols];
        for (int i = 0; i < firstMatrix.length; i++) {
            for (int k = 0; k < secondMatrix.length; k++) {
                double a = firstMatrix[i][k];
                for (int j = 0; j < cols; j++) {
                    result[i][j] += a * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    // Наивная однопоточная версия из лабы 1 (i-j-k)
    public static double[][] multiplyNaive(double[][] firstMatrix, double[][] secondMatrix) {
        double[][] result = new double[firstMatrix.length][secondMatrix[0].length];
        for (int i = 0; i < firstMatrix.length; i++) {
            for (int j = 0; j < secondMatrix[0].length; j++) {
                for (int k = 0; k < firstMatrix[0].length; k++) {
                    result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    private static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int j = 0; j < size; j++) row[j] = random.nextDouble();
        }
        return matrix;
    }

    public static void main(String[] args) {
        int[] sizes = args.length == 0 ? new int[]{1000, 1600}
                : Arrays.stream(args).mapToInt(Integer::parseInt).toArray();
        int runs = 7;
        for (int size : sizes) {
            if (size < 1) throw new IllegalArgumentException("Размер должен быть положительным");
            Random random = new Random(42);
            double[][] a = randomMatrix(size, random);
            double[][] b = randomMatrix(size, random);
            int max = Math.min(size, Runtime.getRuntime().availableProcessors());
            // Индекс 0 — optimized, 1..max — число рабочих потоков, последний — naive.
            int naive = max + 1;
            long[][] times = new long[max + 2][runs];
            System.out.printf("%n%d x %d, median of %d runs%n", size, size, runs);
            double[][] expected = multiplyOptimized(a, b);

            // Первый раунд — прогрев. Остальные семь измеряем со сдвигом порядка.
            for (int run = -1; run < runs; run++) {
                for (int i = 0; i < times.length; i++) {
                    int t = (i + run + 1) % times.length;
                    if (run == -1 && t == 0) continue; // Уже вычислили expected.
                    long start = System.nanoTime();
                    double[][] actual;
                    if (t == 0) actual = multiplyOptimized(a, b);
                    else if (t == naive) actual = multiplyNaive(a, b);
                    else actual = multiplyParallel(a, b, t);
                    if (run >= 0) times[t][run] = System.nanoTime() - start;
                    if (!Arrays.deepEquals(expected, actual)) {
                        throw new IllegalStateException("Результаты не совпали: " + t);
                    }
                }
            }

            for (long[] values : times) Arrays.sort(values);
            int mid = runs / 2;
            long baseline = times[0][mid];
            System.out.printf(Locale.ROOT, "Naive      %10.3f ms%n", times[naive][mid] / 1e6);
            System.out.printf(Locale.ROOT, "Optimized  %10.3f ms%n", baseline / 1e6);
            int best = 1;
            for (int t = 1; t <= max; t++) {
                long median = times[t][mid];
                if (median < times[best][mid]) best = t;
                System.out.printf(Locale.ROOT, "Threads %2d %10.3f ms  %.2fx vs optimized%n",
                        t, median / 1e6, (double) baseline / median);
            }
            System.out.println("Best thread count: " + best);
        }
    }
}
