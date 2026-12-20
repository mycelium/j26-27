import java.util.Random;
import java.util.Arrays;


public class MatrixMultPar {
    public static double[][] multiply_with_optimization(double[][] firstMatrix, double[][] secondMatrix) {

        int lengthFirstMatrixSTR = firstMatrix.length;
        int lengthFirstMatrixRow = firstMatrix[0].length;
        int lengthSecondMatrixRow = secondMatrix[0].length;

        double[][] resultMatrix = new double[lengthFirstMatrixSTR][lengthSecondMatrixRow];

        for (int i = 0; i < lengthFirstMatrixSTR; i++) {
            for (int k = 0; k < lengthFirstMatrixRow; k++) {
                for (int j = 0; j < lengthSecondMatrixRow; j++) {
                    resultMatrix[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                }
            }
        }
        return resultMatrix;
    }


    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int threadCount = Runtime.getRuntime().availableProcessors();
        return multiplyParallel(firstMatrix, secondMatrix, threadCount);
    }


    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {

        int lengthFirstMatrixSTR = firstMatrix.length;
        int lengthFirstMatrixRow = firstMatrix[0].length;
        int lengthSecondMatrixRow = secondMatrix[0].length;

        if (lengthFirstMatrixRow != secondMatrix.length) {
            throw new IllegalArgumentException("Несовместимые размеры матриц");
        }

        double[][] resultMatrix = new double[lengthFirstMatrixSTR][lengthSecondMatrixRow];
        int count = Math.min(threadCount, lengthFirstMatrixSTR);
        Thread[] threads = new Thread[count];

        for (int t = 0; t < count; t++) {

            int start = t * lengthFirstMatrixSTR / count;
            int end = (t + 1) * lengthFirstMatrixSTR / count;

            threads[t] = new Thread(() -> {

                for (int i = start; i < end; i++) {
                    for (int k = 0; k < lengthFirstMatrixRow; k++) {
                        for (int j = 0; j < lengthSecondMatrixRow; j++) {
                            resultMatrix[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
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
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Выполнение прервано", e);
        }
        return resultMatrix;
    }


    public static void main(String[] args) {

        int ColFirstMatrix = 1200;
        int RowFirstColSecondMatrix = 450;
        int RowSecondMatrix = 800;

        Random newRandomaser = new Random(42);

        double[][] matrixA = new double[ColFirstMatrix][RowFirstColSecondMatrix];
        double[][] matrixB = new double[RowFirstColSecondMatrix][RowSecondMatrix];

        for (int i = 0; i < ColFirstMatrix; i++) {
            for (int j = 0; j < RowFirstColSecondMatrix; j++) {
                matrixA[i][j] = newRandomaser.nextDouble();
            }
        }

        for (int i = 0; i < RowFirstColSecondMatrix; i++) {
            for (int j = 0; j < RowSecondMatrix; j++) {
                matrixB[i][j] = newRandomaser.nextDouble();
            }
        }


        int maxThreads = Runtime.getRuntime().availableProcessors();

        long sum = 0;
        double[][] expected = null;


        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            expected = multiply_with_optimization(matrixA, matrixB);
            long end = System.nanoTime();
            sum += end - start;
        }

        double singleTime = sum / 3_000_000.0;
        System.out.printf("Однопоточное умножение: %.2f мс%n", singleTime);

        double bestTime = Double.MAX_VALUE;
        int bestThreads = 1;
        for (int t = 1; t <= maxThreads; t++) {
            sum = 0;

            for (int i = 0; i < 3; i++) {
                long start = System.nanoTime();
                double[][] result = multiplyParallel(matrixA, matrixB, t);
                long end = System.nanoTime();
                sum += end - start;

                if (!Arrays.deepEquals(expected, result)) {
                    throw new IllegalStateException(
                        "Результаты умножения не совпадают"
                    );
                }
            }

            double time = sum / 3_000_000.0;

            System.out.printf("Потоков: %d, время: %.2f мс%n", t, time);

            if (time < bestTime) {
                bestTime = time;
                bestThreads = t;
            }
        }


        System.out.println();
        System.out.println("Оптимальное количество потоков: " + bestThreads);
        System.out.printf("Лучшее время: %.2f мс%n", bestTime);
        System.out.printf("Ускорение: %.2f раза%n", singleTime / bestTime);
    }
}