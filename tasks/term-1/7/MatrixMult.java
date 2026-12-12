import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Supplier;

public class MatrixMult {
    private static final int PREFERRED_THREADS = 20;

    private static void checkSizes(double[][] firstMatrix, double[][] secondMatrix) {
        int firstColumns = columnCount(firstMatrix);
        columnCount(secondMatrix);
        if (firstColumns != secondMatrix.length) {
            throw new IllegalArgumentException("Число столбцов первой матрицы должно совпадать с числом строк второй");
        }
    }

    private static int columnCount(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Матрица не должна быть пустой или равной null");
        }

        int columns = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != columns) {
                throw new IllegalArgumentException("Все строки матрицы должны существовать и иметь одинаковую длину");
            }
        }
        return columns;
    }

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        checkSizes(firstMatrix, secondMatrix);

        int rows = firstMatrix.length;
        int columns = secondMatrix[0].length;
        int commonSize = firstMatrix[0].length;

        double[][] result = new double[rows][columns];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                double sum = 0;
                for (int k = 0; k < commonSize; k++) {
                    sum += firstMatrix[i][k] * secondMatrix[k][j];
                }
                result[i][j] = sum;
            }
        }

        return result;
    }

    public static double[][] multiplyReordered(double[][] firstMatrix, double[][] secondMatrix) {
        checkSizes(firstMatrix, secondMatrix);
        double[][] result = new double[firstMatrix.length][secondMatrix[0].length];
        multiplyRows(firstMatrix, secondMatrix, result, 0, firstMatrix.length);
        return result;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix,
                Math.min(PREFERRED_THREADS, Runtime.getRuntime().availableProcessors()));
    }

    public static double[][] multiplyParallel(
            double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
        checkSizes(firstMatrix, secondMatrix);
        if (threadCount < 1) {
            throw new IllegalArgumentException("Число потоков должно быть положительным");
        }

        int rows = firstMatrix.length;
        double[][] result = new double[rows][secondMatrix[0].length];
        int workers = Math.min(rows, threadCount);
        Thread[] threads = new Thread[workers];

        // Делим строки на диапазоны [from, to), которые не пересекаются.
        for (int i = 0; i < workers; i++) {
            // Считаем произведение в long, чтобы избежать переполнения int.
            int from = (int) ((long) i * rows / workers);
            int to = (int) ((long) (i + 1) * rows / workers);
            threads[i] = new Thread(
                    () -> multiplyRows(firstMatrix, secondMatrix, result, from, to),
                    "matrix-worker-" + i);
        }

        // Сначала запускаем все потоки, чтобы они могли работать одновременно.
        int started = 0;
        try {
            for (Thread thread : threads) {
                thread.start();
                started++;
            }
        } finally {
            // Ждём завершения всех запущенных потоков, даже если вызывающий поток прервали.
            boolean interrupted = false;
            for (int i = 0; i < started; i++) {
                while (true) {
                    try {
                        threads[i].join();
                        break;
                    } catch (InterruptedException e) {
                        interrupted = true;
                    }
                }
            }
            // Восстанавливаем флаг прерывания перед возвратом результата.
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
        return result;
    }

    // Каждый поток записывает только в свои строки. Входные матрицы он читает.
    private static void multiplyRows(
            double[][] firstMatrix, double[][] secondMatrix, double[][] result, int from, int to) {
        int commonSize = secondMatrix.length;
        int columns = secondMatrix[0].length;
        for (int i = from; i < to; i++) {
            for (int k = 0; k < commonSize; k++) {
                double a = firstMatrix[i][k];
                for (int j = 0; j < columns; j++) {
                    result[i][j] += a * secondMatrix[k][j];
                }
            }
        }
    }

    public static double[][] multiplyBlocked(double[][] firstMatrix, double[][] secondMatrix, int blockSize) {
        checkSizes(firstMatrix, secondMatrix);
        if (blockSize <= 0) {
            throw new IllegalArgumentException("Размер блока должен быть положительным");
        }
        int rows = firstMatrix.length;
        int commonSize = firstMatrix[0].length;
        int columns = secondMatrix[0].length;
        double[][] result = new double[rows][columns];
        for (int ii = 0; ii < rows; ii += blockSize) {
            for (int kk = 0; kk < commonSize; kk += blockSize) {
                for (int jj = 0; jj < columns; jj += blockSize) {
                    int iLimit = Math.min(ii + blockSize, rows);
                    int kLimit = Math.min(kk + blockSize, commonSize);
                    int jLimit = Math.min(jj + blockSize, columns);
                    for (int i = ii; i < iLimit; i++) {
                        for (int k = kk; k < kLimit; k++) {
                            double a = firstMatrix[i][k];
                            for (int j = jj; j < jLimit; j++) {
                                result[i][j] += a * secondMatrix[k][j];
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    public static double[][] createMatrix(int rows, int cols) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Размеры матрицы должны быть положительными: " + rows + "x" + cols);
        }

        double[][] matrix = new double[rows][cols];
        Random random = new Random();
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }

    public static void printMatrix(double[][] matrix) {
        for (int i = 0; i < matrix.length; i++) {
            for (int j = 0; j < matrix[0].length; j++) {
                System.out.print(matrix[i][j] + " ");
            }
            System.out.println();
        }
    }

    private static final int RUNS = 7;

    private record Case(String label, int threads, Supplier<double[][]> multiply) {}

    public static void main(String[] args) {
        double[][] a = {{1, 2, 3}, {4, 5, 6}, {-1, 0, 2}};
        double[][] b = {{7, 8}, {9, 10}, {11, 12}};
        double[][] expected = {{58, 64}, {139, 154}, {15, 16}};
        check(expected, MatrixMult.multiplyParallel(a, b));
        check(expected, MatrixMult.multiplyParallel(a, b, 2));
        check(expected, MatrixMult.multiplyParallel(a, b, 8));

        if (args.length == 0) {
            benchmark(1000);
            benchmark(1500);
        }
        for (String arg : args) {
            int size;
            try {
                size = Integer.parseInt(arg);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Размер матрицы должен быть целым числом: " + arg);
            }
            benchmark(size);
        }
    }

    private static void benchmark(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Размер матрицы должен быть положительным");
        }
        Random random = new Random(42);
        double[][] first = randomMatrix(size, random);
        double[][] second = randomMatrix(size, random);
        double[][] expected = multiplyBlocked(first, second, 64);

        List<Case> cases = new ArrayList<>();
        cases.add(new Case("Лаб. 1: блоки по 64", 0, () -> multiplyBlocked(first, second, 64)));
        for (int threads : new int[]{1, 2, 4, 8, 16, 20, 24, 28, 32}) {
            if (threads > size) {
                break;
            }
            int workers = threads;
            cases.add(new Case("Число потоков: " + workers, workers,
                    () -> MatrixMult.multiplyParallel(first, second, workers)));
        }

        // Прогрев JVM перед замерами.
        for (int warmup = 0; warmup < 2; warmup++) {
            for (Case test : cases) {
                check(expected, test.multiply().get());
            }
        }

        System.out.printf("%n%d x %d, медиана %d запусков (мс)%n", size, size, RUNS);
        double[][] samples = new double[cases.size()][RUNS];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < cases.size(); i++) {
            order.add(i);
        }
        // Меняем порядок вариантов в каждом раунде.
        for (int run = 0; run < RUNS; run++) {
            Collections.shuffle(order, random);
            for (int index : order) {
                Case test = cases.get(index);
                long start = System.nanoTime();
                double[][] actual = test.multiply().get();
                samples[index][run] = (System.nanoTime() - start) / 1_000_000.0;
                check(expected, actual); // Проверка уже за пределами замера.
            }
        }

        double best = Double.POSITIVE_INFINITY;
        int bestThreads = 0;
        for (int i = 0; i < cases.size(); i++) {
            Case test = cases.get(i);
            Arrays.sort(samples[i]);
            double median = samples[i][RUNS / 2];
            System.out.printf(Locale.ROOT, "%-24s %9.2f%n", test.label(), median);
            if (test.threads() > 0 && median < best) {
                best = median;
                bestThreads = test.threads();
            }
        }
        System.out.printf(Locale.ROOT, "Лучший результат с %d потоками (%.2f мс)%n", bestThreads, best);
    }

    private static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int j = 0; j < row.length; j++) {
                row[j] = random.nextDouble();
            }
        }
        return matrix;
    }

    private static void check(double[][] expected, double[][] actual) {
        if (!Arrays.deepEquals(expected, actual)) {
            throw new AssertionError("Результат умножения не совпал с ожидаемой матрицей");
        }
    }
}
