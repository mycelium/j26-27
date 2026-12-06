
import java.util.Arrays;
import java.util.Random;

public class MatrixMultPar {

    public static double[][] multiplyOptimized(double[][] firstMatrix, double[][] secondMatrix) {
        int firstRows = firstMatrix.length;
        int commonSize = firstMatrix[0].length;
        int secondCols = secondMatrix[0].length;

        if (commonSize != secondMatrix.length) {
            throw new IllegalArgumentException(
                "Число столбцов первой матрицы не равно числу строк второй!"
            );
        }
        double[][] result = new double[firstRows][secondCols];

        for (int i = 0; i < firstRows; i++) {
            double[] resultRow = result[i];

            for (int k = 0; k < commonSize; k++) {
                double firstElement = firstMatrix[i][k];
                double[] secondRow = secondMatrix[k];

                for (int j = 0; j < secondCols; j++) {
                    resultRow[j] += firstElement * secondRow[j];
                }
            }
        }

        return result;
    }

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		int threadCount = Runtime.getRuntime().availableProcessors();
		return multiplyParallel(firstMatrix, secondMatrix, threadCount);
	}

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
        int firstRows = firstMatrix.length;
        int commonSize = firstMatrix[0].length;
        int secondCols = secondMatrix[0].length;

        if (commonSize != secondMatrix.length) {
            throw new IllegalArgumentException(
                "Число столбцов первой матрицы не равно числу строк второй!"
            );
        }

        if (threadCount <= 0) {
            throw new IllegalArgumentException(
                "Количество потоков должно быть больше 0"
            );
        }

        double[][] result = new double[firstRows][secondCols];

        int rowsPerThread = (int) Math.ceil((double) firstRows / threadCount);
        Thread[] threads = new Thread[threadCount];

        for (int t = 0; t < threadCount; t++) {
            int startRow = t * rowsPerThread;
            int endRow = Math.min(startRow + rowsPerThread, firstRows);

            if (startRow >= firstRows) {
                break;
            }

            threads[t] = new Thread(() -> {
                for (int i = startRow; i < endRow; i++) {
                    double[] resultRow = result[i];

                    for (int k = 0; k < commonSize; k++) {
                        double firstElement = firstMatrix[i][k];
                        double[] secondRow = secondMatrix[k];

                        for (int j = 0; j < secondCols; j++) {
                            resultRow[j] += firstElement * secondRow[j];
                        }
                    }
                }
            });

            threads[t].start();
        }

        for (int t = 0; t < threadCount; t++) {
            if (threads[t] != null) {
                try {
                    threads[t].join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(
                        "Ожидание потока прервано", e
                    );
                }
            }
        }

        return result;
    }

    public static void printMatrix(double[][] matrix) {
        for (double[] row : matrix) {
            System.out.println(Arrays.toString(row));
        }
    }

    public static double[][] randomMatrix(int rows, int cols, Random random) {
        double[][] matrix = new double[rows][cols];

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }

    public static void main(String[] args) {
        double[][] smallFirst = {{1, 2, 3}, {4, 5, 6}};
        double[][] smallSecond = {{1, 2}, {3, 4}, {5, 6}};

        printMatrix(multiplyParallel(smallFirst, smallSecond, 3));

        double[][] sequentialResult = multiplyOptimized(smallFirst, smallSecond);
        double[][] parallelResult = multiplyParallel(smallFirst, smallSecond);

        System.out.println("Совпадение маленьких матриц: "
                + Arrays.deepEquals(sequentialResult, parallelResult));

        Random random = new Random(42);
        int[] sizes = {200, 500, 1000};
        int[] threadCounts = {1, 2, 4, 8, 16};

        int warmup = 5;
        int repeats = 5;
        for (int size : sizes) {
            double[][] firstMatrix = randomMatrix(size, size, random);
            double[][] secondMatrix = randomMatrix(size, size, random);
            for (int i = 0; i < warmup; i++) {
                multiplyOptimized(firstMatrix, secondMatrix);
                for (int threadCount : threadCounts) {
                    multiplyParallel(firstMatrix, secondMatrix, threadCount);
                }
            }

            double totalSequentialTime = 0;
            double[][] sequentialResultBig = null;

            for (int i = 0; i < repeats; i++) {
                long start = System.nanoTime();
                sequentialResultBig = multiplyOptimized(firstMatrix, secondMatrix);
                long end = System.nanoTime();
                totalSequentialTime += (end - start) / 1_000_000.0;
            }
            double sequentialTimeMs = totalSequentialTime / repeats;

            System.out.printf("%nРазмер матриц: %dx%d%n", size, size);
            System.out.printf(
                "Последовательный алгоритм: %.2f мс%n",
                sequentialTimeMs
            );

            for (int threadCount : threadCounts) {
                double totalParallelTime = 0;
                double[][] parallelResultBig = null;

                for (int i = 0; i < repeats; i++) {
                    long start = System.nanoTime();
                    parallelResultBig = multiplyParallel(firstMatrix, secondMatrix, threadCount);
                    long end = System.nanoTime();
                    totalParallelTime += (end - start) / 1_000_000.0;
                }
                double parallelTimeMs = totalParallelTime / repeats;

                boolean equals = Arrays.deepEquals(
                    sequentialResultBig, parallelResultBig
                );
                double speedup = sequentialTimeMs / parallelTimeMs;
                System.out.printf(
                    "Потоков: %d | Среднее время: %.2f мс | Ускорение: %.2f | Совпадают: %b%n",
                    threadCount,
                    parallelTimeMs,
                    speedup,
                    equals
                );
            }
        }
    }
}
