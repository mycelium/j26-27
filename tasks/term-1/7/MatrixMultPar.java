import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class MatrixMultPar {
    private static final int processors = Runtime.getRuntime().availableProcessors();

    private static int columns(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Матрица должна быть непустой");
        }
        int width = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != width) {
                throw new IllegalArgumentException("Строки матрицы должны иметь одинаковую длину");
            }
        }
        return width;
    }

    private static double[][] createResult(double[][] first, double[][] second) {
        if (second == null || columns(first) != second.length) {
            throw new IllegalArgumentException("Размеры матриц не подходят для перемножения");
        }
        return new double[first.length][columns(second)];
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result,
                                     int startRow, int endRow) {
        for (int i = startRow; i < endRow; i++) {
            for (int k = 0; k < second.length; k++) {
                for (int j = 0; j < second[k].length; j++) {
                    result[i][j] += first[i][k] * second[k][j];
                }
            }
        }
    }

    public static double[][] multiplySequential(double[][] first, double[][] second) {
        double[][] result = createResult(first, second);
        multiplyRows(first, second, result, 0, first.length);
        return result;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, Integer.getInteger("threads", processors));
    }

    private static double[][] multiplyParallel(double[][] first, double[][] second, int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException("Количество потоков должно быть положительным");
        }
        double[][] result = createResult(first, second);
        int count = Math.min(threadCount, first.length);
        Thread[] workers = new Thread[count];

        for (int i = 0; i < count; i++) {
            int start = (int) ((long) i * first.length / count);
            int end = (int) ((long) (i + 1) * first.length / count);
            workers[i] = new Thread(() -> multiplyRows(first, second, result, start, end));
            workers[i].start();
        }

        try {
            for (Thread worker : workers) {
                worker.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Умножение прервано", e);
        }
        return result;
    }

    private static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int j = 0; j < size; j++) {
                row[j] = random.nextInt(101);
            }
        }
        return matrix;
    }

    private static double measure(double[][] first, double[][] second, double[][] expected, int threads) {
        long[] times = new long[5];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            double[][] result = threads == 0
                    ? multiplySequential(first, second)
                    : multiplyParallel(first, second, threads);
            times[i] = System.nanoTime() - start;

            if (!Arrays.deepEquals(result, expected)) {
                throw new IllegalStateException("Результаты умножения не совпадают");
            }
        }
        Arrays.sort(times);
        return times[times.length / 2] / 1_000_000.0;
    }

    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        int limit = args.length > 1 ? Integer.parseInt(args[1]) : processors;
        if (size < 1 || limit < 1) {
            throw new IllegalArgumentException("Размер и число потоков должны быть положительными");
        }

        Random random = new Random(7);
        double[][] first = randomMatrix(size, random);
        double[][] second = randomMatrix(size, random);
        System.out.printf("Матрицы %d × %d, доступно процессоров: %d%n", size, size, processors);

        double[][] expected = multiplySequential(first, second);
        if (!Arrays.deepEquals(expected, multiplyParallel(first, second))) {
            throw new IllegalStateException("Ошибка при проверке multiplyParallel");
        }

        double sequential = measure(first, second, expected, 0);
        System.out.printf(Locale.US, "Один поток без создания Thread: %.2f мс%n", sequential);
        System.out.println("| Потоки | Время, мс | Ускорение |");
        System.out.println("| ---: | ---: | ---: |");

        int bestCount = 1;
        double bestTime = Double.POSITIVE_INFINITY;
        for (int count = 1; count <= Math.min(limit, size); count++) {
            double time = measure(first, second, expected, count);
            System.out.printf(Locale.US, "| %d | %.2f | %.2fx |%n", count, time, sequential / time);
            if (time < bestTime) {
                bestTime = time;
                bestCount = count;
            }
        }
        System.out.printf(Locale.US, "Лучший параллельный вариант: %d потоков, %.2f мс%n", bestCount, bestTime);
        if (bestTime >= sequential) {
            System.out.println("Последовательный вариант не медленнее параллельного.");
        }
    }
}
