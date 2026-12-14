public class MatrixMultPar {
    private static final int THREADS = Runtime.getRuntime().availableProcessors();

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        int rowsA = firstMatrix.length;
        int columnsA = firstMatrix[0].length;
        int rowsB = secondMatrix.length;
        int columnsB = secondMatrix[0].length;

        if (columnsA != rowsB) {
            throw new IllegalArgumentException("Матрицы нельзя перемножить");
        }

        double[][] result = new double[rowsA][columnsB];
        for (int i = 0; i < rowsA; i++) {
            for (int k = 0; k < columnsA; k++) {
                for (int j = 0; j < columnsB; j++) {
                    result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, THREADS);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix,
                                              int threadCount) {
        int rowsA = firstMatrix.length;
        int columnsA = firstMatrix[0].length;
        int rowsB = secondMatrix.length;
        int columnsB = secondMatrix[0].length;

        if (columnsA != rowsB) {
            throw new IllegalArgumentException("Матрицы нельзя перемножить");
        }
        if (threadCount < 1) {
            throw new IllegalArgumentException("Число потоков должно быть положительным");
        }

        threadCount = Math.min(threadCount, rowsA);
        double[][] result = new double[rowsA][columnsB];
        Thread[] threads = new Thread[threadCount];

        for (int t = 0; t < threadCount; t++) {
            int from = (int) ((long) t * rowsA / threadCount);
            int to = (int) ((long) (t + 1) * rowsA / threadCount);

            threads[t] = new Thread(() -> {
                for (int i = from; i < to; i++) {
                    for (int k = 0; k < columnsA; k++) {
                        for (int j = 0; j < columnsB; j++) {
                            result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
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
            throw new RuntimeException("Ожидание потока прервано", e);
        }
        return result;
    }

    public static double[][] createMatrix(int rows, int columns) {
        double[][] matrix = new double[rows][columns];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                matrix[i][j] = Math.random();
            }
        }
        return matrix;
    }

    private static void checkResult(double[][] expected, double[][] actual) {
        for (int i = 0; i < expected.length; i++) {
            for (int j = 0; j < expected[i].length; j++) {
                if (expected[i][j] != actual[i][j]) {
                    throw new IllegalStateException("Результаты не совпадают в строке " + i
                            + ", столбце " + j);
                }
            }
        }
    }

    public static void main(String[] args) {
        int size = 1000;
        if (args.length > 0) {
            size = Integer.parseInt(args[0]);
        }
        if (size < 1) {
            throw new IllegalArgumentException("Размер должен быть положительным");
        }

        int maxThreads = Math.min(size, THREADS);
        int repeats = 3;
        double[][] a = createMatrix(size, size);
        double[][] b = createMatrix(size, size);

        System.out.println("Размер матриц: " + size + " x " + size);
        System.out.println("Замеров на каждый вариант: " + repeats);

        double[][] expected = multiply(a, b);
        double[][] actual = multiplyParallel(a, b);
        checkResult(expected, actual);

        long total = 0;
        for (int i = 0; i < repeats; i++) {
            long start = System.nanoTime();
            multiply(a, b);
            total += System.nanoTime() - start;
        }
        double singleTime = total / 1000000.0 / repeats;
        System.out.printf("Метод из первой лабы: %.2f мс%n%n", singleTime);
        System.out.println("Потоки    Время, мс");

        double bestTime = Double.MAX_VALUE;
        int bestThreads = 1;

        for (int count = 1; count <= maxThreads; count++) {
            total = 0;
            for (int i = 0; i < repeats; i++) {
                long start = System.nanoTime();
                actual = multiplyParallel(a, b, count);
                total += System.nanoTime() - start;
            }

            double time = total / 1000000.0 / repeats;
            checkResult(expected, actual);
            System.out.printf("%6d    %9.2f%n", count, time);
            if (time < bestTime) {
                bestTime = time;
                bestThreads = count;
            }
        }

        System.out.println();
        System.out.printf("Минимальное время: %.2f мс (потоков: %d)%n", bestTime, bestThreads);
        System.out.printf("Ускорение: %.2f%n", singleTime / bestTime);
    }
}
