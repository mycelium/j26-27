import java.util.Arrays;
import java.util.Random;

public class MatrixMult {
    private static int threadCount = 3;

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        checkMatrices(firstMatrix, secondMatrix);
        return multiplyNaive(firstMatrix, secondMatrix);
    }

    public static double[][] multiplyNaive(double[][] a, double[][] b) {
        int n = a.length, m = b.length, p = b[0].length;
        double[][] c = new double[n][p];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < p; j++) 
                for (int k = 0; k < m; k++) 
                    c[i][j] += a[i][k] * b[k][j]; 
        return c;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, threadCount);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix,
                                              int count) {
        checkMatrices(firstMatrix, secondMatrix);
        if (count < 1) {
            throw new IllegalArgumentException("Количество потоков должно быть положительным");
        }

        int rows = firstMatrix.length;
        double[][] result = new double[rows][secondMatrix[0].length];
        count = Math.min(count, rows);
        Thread[] threads = new Thread[count];

        int rowsPerThread = rows / count;
        int remainder = rows % count;
        int start = 0;

        for (int i = 0; i < count; i++) {
            int end = start + rowsPerThread;
            if (i < remainder) {
                end++;
            }
            threads[i] = new MatrixThread(firstMatrix, secondMatrix, result, start, end);
            threads[i].start();
            start = end;
        }

        for (int i = 0; i < count; i++) {
            try {
                threads[i].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Ожидание потоков прервано", e);
            }
        }
        return result;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result,
                                     int start, int end) {
        for (int i = start; i < end; i++) {
            for (int j = 0; j < second[0].length; j++) {
                double sum = 0;
                for (int k = 0; k < second.length; k++) {
                    sum += first[i][k] * second[k][j];
                }
                result[i][j] = sum;
            }
        }
    }

    private static class MatrixThread extends Thread {
        double[][] first;
        double[][] second;
        double[][] result;
        int start;
        int end;

        MatrixThread(double[][] first, double[][] second, double[][] result, int start, int end) {
            this.first = first;
            this.second = second;
            this.result = result;
            this.start = start;
            this.end = end;
        }

        @Override
        public void run() {
            multiplyRows(first, second, result, start, end);
        }
    }

    private static void checkMatrices(double[][] first, double[][] second) {
        if (first == null || second == null || first.length == 0 || second.length == 0
                || first[0] == null || second[0] == null
                || first[0].length == 0 || second[0].length == 0) {
            throw new IllegalArgumentException("Матрицы не должны быть пустыми");
        }
        for (int i = 0; i < first.length; i++) {
            if (first[i] == null || first[i].length != first[0].length) {
                throw new IllegalArgumentException("Первая матрица должна быть прямоугольной");
            }
        }
        for (int i = 0; i < second.length; i++) {
            if (second[i] == null || second[i].length != second[0].length) {
                throw new IllegalArgumentException("Вторая матрица должна быть прямоугольной");
            }
        }
        if (first[0].length != second.length) {
            throw new IllegalArgumentException("Размеры матриц не подходят для умножения");
        }
    }

    private static double[][] createMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }
        return matrix;
    }

    public static boolean equalMatrices(double[][] first, double[][] second) {
        if (first.length != second.length) {
            return false;
        }
        for (int i = 0; i < first.length; i++) {
            if (first[i].length != second[i].length) {
                return false;
            }
            for (int j = 0; j < first[i].length; j++) {
                if (Double.compare(first[i][j], second[i][j]) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void main(String[] args) {
        int size = 800;
        if (args.length > 0) {
            size = Integer.parseInt(args[0]);
        }
        if (size < 1) {
            System.out.println("Размер матриц должен быть положительным");
            return;
        }
        int processors = Runtime.getRuntime().availableProcessors();
        int maxThreads = Math.min(processors, size);
        int repeats = 3;
        Random random = new Random(7);
        double[][] first = createMatrix(size, random);
        double[][] second = createMatrix(size, random);

        System.out.println("Размер матриц: " + size + " x " + size);
        System.out.println("Доступно логических процессоров: " + processors);
        System.out.println("Измерений для каждого варианта: " + repeats);

        double[][] expected = multiply(first, second);
        long[] times = new long[repeats];
        for (int i = 0; i < repeats; i++) {
            long start = System.nanoTime();
            double[][] result = multiply(first, second);
            times[i] = System.nanoTime() - start;
            if (!equalMatrices(expected, result)) {
                throw new IllegalStateException("Результаты не совпадают");
            }
        }
        Arrays.sort(times);
        double sequentialTime = times[repeats / 2] / 1_000_000.0;
        System.out.printf("Однопоточное умножение: %.2f мс%n%n", sequentialTime);
        System.out.printf("%10s %15s %15s%n", "Потоки", "Время, мс", "Ускорение");

        double bestTime = Double.MAX_VALUE;
        int bestCount = 1;
        for (int count = 1; count <= maxThreads; count++) {
            threadCount = count;
            if (!equalMatrices(expected, multiplyParallel(first, second))) {
                throw new IllegalStateException("Результаты не совпадают");
            }
            for (int i = 0; i < repeats; i++) {
                long start = System.nanoTime();
                double[][] result = multiplyParallel(first, second);
                times[i] = System.nanoTime() - start;
                if (!equalMatrices(expected, result)) {
                    throw new IllegalStateException("Результаты не совпадают");
                }
            }
            Arrays.sort(times);
            double parallelTime = times[repeats / 2] / 1_000_000.0;
            System.out.printf("%10d %15.2f %14.2fx%n", count, parallelTime,
                              sequentialTime / parallelTime);
            if (parallelTime < bestTime) {
                bestTime = parallelTime;
                bestCount = count;
            }
        }
        threadCount = bestCount;
        System.out.println("\nЛучшее количество потоков: " + bestCount);
        System.out.printf("Лучшее время: %.2f мс%n", bestTime);
        System.out.printf("Ускорение: %.2fx%n", sequentialTime / bestTime);
        if (bestTime >= sequentialTime) {
            System.out.println("На этом размере однопоточная версия не медленнее");
        }
        System.out.println("Результаты всех умножений совпадают");
    }
}
