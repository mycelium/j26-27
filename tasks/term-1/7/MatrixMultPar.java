import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {
    public static void main(String[] args){
        if (args.length > 2){
            System.out.println("Usage: java MatrixMultPar.java [size] [repeats]");
            return;
        }
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1024;
        int repeats = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        if (size < 1 || repeats < 1){
            throw new IllegalArgumentException("Size and repeats must be positive.");
        }

        double[][] firstMatrix = randomMatrix(size); // Генерация не входит в замеры
        double[][] secondMatrix = randomMatrix(size);
        int maxThreads = Math.min(Runtime.getRuntime().availableProcessors(), size);
        System.out.printf("Matrix size: %d x %d, repeats: %d, available processors: %d%n",
                size, size, repeats, Runtime.getRuntime().availableProcessors());

        double[][] expected = multiply(firstMatrix, secondMatrix); // Прогрев однопоточной версии
        long sequentialTotal = 0;
        for (int repeat = 0; repeat < repeats; repeat++){
            long start = System.nanoTime();
            expected = multiply(firstMatrix, secondMatrix);
            sequentialTotal += System.nanoTime() - start;
        }
        double sequentialSeconds = sequentialTotal / (double) repeats / 1e9;
        System.out.printf(Locale.ROOT, "Sequential average: %.4f s%n", sequentialSeconds);
        System.out.printf("%7s %12s %10s%n", "Threads", "Average (s)", "Speedup");

        int bestThreads = 1;
        double bestSeconds = Double.POSITIVE_INFINITY;
        for (int threads = 1; threads <= maxThreads; threads++){
            checkResult(expected, multiplyParallel(firstMatrix, secondMatrix, threads)); // Прогрев текущего числа потоков
            long parallelTotal = 0;
            for (int repeat = 0; repeat < repeats; repeat++){
                long start = System.nanoTime();
                double[][] actual = multiplyParallel(firstMatrix, secondMatrix, threads);
                parallelTotal += System.nanoTime() - start;
                checkResult(expected, actual); // Проверка результата выполняется вне замера
            }
            double parallelSeconds = parallelTotal / (double) repeats / 1e9;
            System.out.printf(Locale.ROOT, "%7d %12.4f %9.2fx%n",
                    threads, parallelSeconds, sequentialSeconds / parallelSeconds);
            if (parallelSeconds < bestSeconds){
                bestSeconds = parallelSeconds;
                bestThreads = threads;
            }
        }
        System.out.printf("Results match for all thread counts%nBest thread count for this run: %d%n", bestThreads);
    }

    static double[][] randomMatrix(int n){ // Генератор из лабы 1 с фиксированным seed
        double[][] m = new double[n][n];
        Random r = new Random(1);
        for (int i = 0; i < n; i++){
            for (int j = 0; j < n; j++){
                m[i][j] = r.nextDouble();
            }
        }
        return m;
    }

    private static void checkResult(double[][] expected, double[][] actual){
        for (int i = 0; i < expected.length; i++){
            for (int j = 0; j < expected[i].length; j++){
                if (!Double.isFinite(actual[i][j]) || Math.abs(expected[i][j] - actual[i][j]) > 1e-9){
                    throw new IllegalStateException("Results differ at [" + i + "][" + j + "]");
                }
            }
        }
    }

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix){ // однопоточная реализация из 1-ой лабы
        if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0) return null;
        int M = firstMatrix.length; // кол-во строк firstMatrix
        int K = firstMatrix[0].length; // кол-во столбцов firstMatrix (и строк secondMatrix)
        int N = secondMatrix[0].length; // кол-во стоблцов secondMatrix

        if (K != secondMatrix.length){
            throw new IllegalArgumentException("Столбцы firstMatrix (" + K + ") должны быть равны строкам secondMatrix (" + secondMatrix.length + ")");
        }
        double[][] thirdMatrix = new double[M][N];
        final int BLOCK_SIZE = 64; // оптимальный размер блока для процессорного кэша double-элементов

        for (int si = 0; si < M; si += BLOCK_SIZE){ // внешние циклы делят матрицы на блоки
            int iMax = Math.min(si + BLOCK_SIZE, M);
            for (int sk = 0; sk < K; sk += BLOCK_SIZE){
                int kMax = Math.min(sk + BLOCK_SIZE, K);
                for (int sj = 0; sj < N; sj += BLOCK_SIZE){
                    int jMax = Math.min(sj + BLOCK_SIZE, N);

                    for (int i = si; i < iMax; i++){
                        for (int k = sk; k < kMax; k++){
                            for (int j = sj; j < jMax; j++){
                                thirdMatrix[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                            }
                        }
                    }

                }
            }
        }
        return thirdMatrix;
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix){ // Использует число доступных процессоров
        return multiplyParallel(firstMatrix, secondMatrix, Runtime.getRuntime().availableProcessors());
    }

    private static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threadCount){ // Раздаёт потокам разные строки результата
        if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0){
            return null;
        }
        if (firstMatrix[0] == null || secondMatrix[0] == null){
            throw new IllegalArgumentException("Matrix rows cannot be null.");
        }
        if (threadCount < 1){
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int sharedSize = firstMatrix[0].length;
        int columns = secondMatrix[0].length;
        if (sharedSize != secondMatrix.length){
            throw new IllegalArgumentException("Columns of the first matrix must equal rows of the second matrix.");
        }
        validateRows(firstMatrix, sharedSize);
        validateRows(secondMatrix, columns);

        double[][] result = new double[rows][columns];
        int workerCount = Math.min(threadCount, rows);
        int rowsPerWorker = (rows + workerCount - 1) / workerCount;
        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        List<Future<?>> tasks = new ArrayList<>();

        try{ // Запускает задачи и ожидает их завершения
            for (int firstRow = 0; firstRow < rows; firstRow += rowsPerWorker){
                int startRow = firstRow;
                int endRow = Math.min(startRow + rowsPerWorker, rows);
                tasks.add(executor.submit(() -> {
                    for (int i = startRow; i < endRow; i++){
                        for (int k = 0; k < sharedSize; k++){
                            double value = firstMatrix[i][k];
                            for (int j = 0; j < columns; j++){
                                result[i][j] += value * secondMatrix[k][j];
                            }
                        }
                    }
                }));
            }
            for (Future<?> task : tasks){
                task.get();
            }
        }catch(InterruptedException exception){ // Восстанавливает флаг прерывания
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication was interrupted.", exception);
        }catch(ExecutionException exception){ // Передаёт ошибку из рабочего потока
            throw new IllegalStateException("A worker failed during matrix multiplication.", exception.getCause());
        }finally{ // Останавливает пул потоков после вычисления
            executor.shutdownNow();
        }

        return result;
    }

    private static void validateRows(double[][] matrix, int expectedColumns){ // Проверяет одинаковую длину строк
        for (double[] row : matrix){
            if (row == null || row.length != expectedColumns){
                throw new IllegalArgumentException("Matrix rows must all have the same length.");
            }
        }
    }
}
