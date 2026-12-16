public class MatrixMultPar {
    private static final int THREAD_COUNT = 12;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiply(firstMatrix, secondMatrix, THREAD_COUNT);
    }

    static double[][] multiply(double[][] first, double[][] second, int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException("Число потоков должно быть положительным.");
        }
        if (columns(first) != second.length) {
            throw new IllegalArgumentException("Несовместимые размеры матриц.");
        }
        double[][] result = new double[first.length][columns(second)];
        int count = Math.min(threadCount, first.length);
        if (count == 1) {
            multiplyRows(first, second, result, 0, first.length);
            return result;
        }

        Thread[] threads = new Thread[count];
        for (int i = 0; i < count; i++) {
            int start = i * first.length / count;
            int end = (i + 1) * first.length / count;
            threads[i] = new Thread(() -> multiplyRows(first, second, result, start, end));
            threads[i].start();
        }

        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Умножение прервано.", e);
        }
        return result;
    }

    private static int columns(double[][] matrix) {
        if (matrix.length == 0 || matrix[0].length == 0) {
            throw new IllegalArgumentException("Матрица пуста.");
        }
        for (double[] row : matrix) {
            if (row.length != matrix[0].length) {
                throw new IllegalArgumentException("Строки матрицы имеют разную длину.");
            }
        }
        return matrix[0].length;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result,
                                     int start, int end) {
        for (int i = start; i < end; i++) {
            for (int k = 0; k < second.length; k++) {
                double value = first[i][k];
                for (int j = 0; j < second[0].length; j++) {
                    result[i][j] += value * second[k][j];
                }
            }
        }
    }

    private static double[][] createMatrix(int size) {
        double[][] matrix = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = i * size + j;
            }
        }
        return matrix;
    }

    public static void main(String[] args) {
        int[] counts = {1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 16};
        int runs = 3;
        for (int size : new int[]{1500, 2000}) {
            double[][] first = createMatrix(size);
            double[][] second = createMatrix(size);
            multiplyParallel(first, second);

            System.out.printf("%d x %d%n", size, size);
            double singleTime = 0;
            for (int count : counts) {
                long start = System.nanoTime();
                for (int run = 0; run < runs; run++) {
                    multiply(first, second, count);
                }
                double time = (System.nanoTime() - start) / 1_000_000.0 / runs;
                if (count == 1) {
                    singleTime = time;
                }
                System.out.printf("Потоков: %2d, время: %8.2f мс, ускорение: %.2f%n",
                        count, time, singleTime / time);
            }
        }
    }
}
