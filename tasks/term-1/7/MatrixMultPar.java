import java.util.Arrays;
import java.util.Locale;
import java.util.Random;

public class MatrixMultPar {
  private static final int WARMUP_RUNS = 5;
  private static final int MEASURED_RUNS = 5;

  public static double[][] multiplyOptimized(double[][] firstMatrix, double[][] secondMatrix) {
    double[][] result = createResult(firstMatrix, secondMatrix);
    multiplyRows(firstMatrix, secondMatrix, result, 0, result.length);
    return result;
  }

  public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
    return multiplyParallel(firstMatrix, secondMatrix, Runtime.getRuntime().availableProcessors());
  }

  public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount) {
    if (threadCount <= 0) {
      throw new IllegalArgumentException("Количество потоков должно быть положительным");
    }

    double[][] result = createResult(firstMatrix, secondMatrix);
    int rows = result.length;
    Thread[] workers = new Thread[Math.min(threadCount, rows)];

    for (int t = 0; t < workers.length; t++) {
      int startRow = (int) ((long) t * rows / workers.length);
      int endRow = (int) ((long) (t + 1) * rows / workers.length);
      workers[t] = new Thread(() -> multiplyRows(firstMatrix, secondMatrix, result, startRow, endRow));
      workers[t].start();
    }

    try {
      for (Thread worker : workers) {
        worker.join();
      }
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Ожидание завершения потоков прервано", exception);
    }
    return result;
  }

  private static void multiplyRows(double[][] firstMatrix, double[][] secondMatrix, double[][] result,
                                   int startRow, int endRow) {
    for (int i = startRow; i < endRow; i++) {
      double[] firstRow = firstMatrix[i];
      double[] resultRow = result[i];
      for (int k = 0; k < firstRow.length; k++) {
        double firstValue = firstRow[k];
        double[] secondRow = secondMatrix[k];
        for (int j = 0; j < resultRow.length; j++) {
          resultRow[j] += firstValue * secondRow[j];
        }
      }
    }
  }

  private static double[][] createResult(double[][] firstMatrix, double[][] secondMatrix) {
    int sharedDimension = columnCount(firstMatrix, "Первая матрица");
    int resultColumns = columnCount(secondMatrix, "Вторая матрица");
    if (sharedDimension != secondMatrix.length) {
      throw new IllegalArgumentException(
              "Количество столбцов первой матрицы должно совпадать с количеством строк второй");
    }
    return new double[firstMatrix.length][resultColumns];
  }

  private static int columnCount(double[][] matrix, String name) {
    if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
      throw new IllegalArgumentException(name + " должна содержать непустые строки");
    }
    int columns = matrix[0].length;
    for (double[] row : matrix) {
      if (row == null || row.length != columns) {
        throw new IllegalArgumentException(name + " должна быть прямоугольной");
      }
    }
    return columns;
  }

  private static double[][] randomMatrix(int size, Random random) {
    double[][] matrix = new double[size][size];
    for (double[] row : matrix) {
      for (int j = 0; j < size; j++) {
        row[j] = random.nextDouble();
      }
    }
    return matrix;
  }

  private static void verifyMultiplication() {
    double[][] first = {{1, 2, 3}, {4, 5, 6}};
    double[][] second = {{7, 8}, {9, 10}, {11, 12}};
    double[][] expected = {{58, 64}, {139, 154}};
    if (!Arrays.deepEquals(expected, multiplyOptimized(first, second))
            || !Arrays.deepEquals(expected, multiplyParallel(first, second))) {
      throw new AssertionError("Ошибка при умножении прямоугольных матриц");
    }
  }

  private static void benchmark(int size) {
    Random random = new Random(42);
    double[][] first = randomMatrix(size, random);
    double[][] second = randomMatrix(size, random);
    double[][] expected = multiplyOptimized(first, second);
    int maxThreads = Math.min(size, Runtime.getRuntime().availableProcessors());
    long[][] times = new long[maxThreads + 1][MEASURED_RUNS];

    // Вариант 0 выполняется в основном потоке. В каждом раунде меняем порядок запуска
    for (int round = 0; round < WARMUP_RUNS + MEASURED_RUNS; round++) {
      for (int i = 0; i < times.length; i++) {
        int threads = (round + i) % times.length;
        long start = System.nanoTime();
        double[][] result = threads == 0
                ? multiplyOptimized(first, second)
                : multiplyParallel(first, second, threads);
        long elapsed = System.nanoTime() - start;
        if (round >= WARMUP_RUNS) {
          times[threads][round - WARMUP_RUNS] = elapsed;
        }
        if (!Arrays.deepEquals(expected, result)) {
          throw new AssertionError("Результаты умножения не совпадают при числе потоков " + threads);
        }
      }
    }

    printResults(size, times);
  }

  private static void printResults(int size, long[][] times) {
    double[] medians = new double[times.length];
    for (int i = 0; i < times.length; i++) {
      Arrays.sort(times[i]);
      medians[i] = times[i][MEASURED_RUNS / 2] / 1e6;
    }

    System.out.printf("%nМатрицы %d × %d%n", size, size);
    System.out.printf(Locale.ROOT, "Последовательно: %.3f мс%n", medians[0]);
    int best = 1;
    for (int threads = 1; threads < medians.length; threads++) {
      System.out.printf(Locale.ROOT, "Потоков: %d | Медиана: %.3f мс | Ускорение: %.2f×%n",
              threads, medians[threads], medians[0] / medians[threads]);
      if (medians[threads] < medians[best]) {
        best = threads;
      }
    }
    System.out.println("Лучшее число потоков: " + best);
  }

  public static void main(String[] args) {
    verifyMultiplication();
    for (int size : new int[]{200, 500, 1000}) {
      benchmark(size);
    }
  }
}
