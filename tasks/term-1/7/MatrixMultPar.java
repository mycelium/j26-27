import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class MatrixMult {
    private static final int DEFAULT_THREADS = 8;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int available = Runtime.getRuntime().availableProcessors();
        return multiplyParallel(firstMatrix, secondMatrix, Math.min(DEFAULT_THREADS, available));
    }

    static double[][] multiplyParallel(double[][] a, double[][] b, int threads) {
        if (threads < 1 || a.length == 0 || b.length == 0 || a[0].length != b.length) {
            throw new IllegalArgumentException("Проверьте размеры матриц и число потоков");
        }
        int rows = a.length;
        int cols = b[0].length;
        for (double[] row : a) {
            if (row.length != b.length) throw new IllegalArgumentException("Разная длина строк A");
        }
        for (double[] row : b) {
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
                    for (int k = 0; k < b.length; k++) {
                        double value = a[i][k];
                        double[] source = b[k];
                        double[] target = result[i];
                        for (int j = 0; j < cols; j++) {
                            target[j] += value * source[j];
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

    // Медленная эталонная версия (i-j-k)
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
            long[][] times = new long[max + 1][runs];
            System.out.printf("%n%d x %d, median of %d runs%n", size, size, runs);

            // Вариант 0 — эталон из лабы 1. Прогреваем все варианты.
            double[][] expected = multiplyNaive(a, b);
            for (int t = 1; t <= max; t++) {
                if (!Arrays.deepEquals(expected, multiplyParallel(a, b, t))) {
                    throw new IllegalStateException("Ошибка при прогреве: " + t);
                }
            }
            for (int run = 0; run < runs; run++) {
                for (int i = 0; i <= max; i++) {
                    int t = (run + i) % (max + 1);
                    long start = System.nanoTime();
                    double[][] actual = t == 0 ? multiplyNaive(a, b) : multiplyParallel(a, b, t);
                    times[t][run] = System.nanoTime() - start;
                    if (!Arrays.deepEquals(expected, actual)) {
                        throw new IllegalStateException("Результаты не совпали: " + t);
                    }
                }
            }

            int best = 1;
            for (int t = 0; t <= max; t++) {
                Arrays.sort(times[t]);
                long median = times[t][runs / 2];
                if (t > 0 && median < times[best][runs / 2]) best = t;
                System.out.printf(Locale.ROOT, "%-6s %10.3f ms%n", t == 0 ? "Lab 1" : t, median / 1e6);
            }
            System.out.printf(Locale.ROOT, "Best thread count: %d, %.2fx vs Lab 1, %.2fx vs 1 thread%n",
                    best, (double) times[0][runs / 2] / times[best][runs / 2],
                    (double) times[1][runs / 2] / times[best][runs / 2]);
        }
    }
}
