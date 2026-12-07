import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {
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
            throw new IllegalArgumentException("Строки матриц не могут быть null.");
        }
        if (threadCount < 1){
            throw new IllegalArgumentException("Число потоков должно быть положительным.");
        }

        int rows = firstMatrix.length;
        int sharedSize = firstMatrix[0].length;
        int columns = secondMatrix[0].length;
        if (sharedSize != secondMatrix.length){
            throw new IllegalArgumentException("Число столбцов первой матрицы должно совпадать с числом строк второй.");
        }
        double[][] result = new double[rows][columns];
        final int BLOCK_SIZE = 64;
        int workerCount = Math.min(threadCount, rows);
        int rowsPerWorker = (rows + workerCount - 1) / workerCount;
        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        List<Future<?>> tasks = new ArrayList<>();

        try{ // Запускает задачи и ожидает их завершения
            for (int firstRow = 0; firstRow < rows; firstRow += rowsPerWorker){
                int startRow = firstRow;
                int endRow = Math.min(startRow + rowsPerWorker, rows);
                tasks.add(executor.submit(() -> {
                    for (int si = startRow; si < endRow; si += BLOCK_SIZE){ // Блочное умножение строк текущего потока
                        int iMax = Math.min(si + BLOCK_SIZE, endRow);
                        for (int sk = 0; sk < sharedSize; sk += BLOCK_SIZE){
                            int kMax = Math.min(sk + BLOCK_SIZE, sharedSize);
                            for (int sj = 0; sj < columns; sj += BLOCK_SIZE){
                                int jMax = Math.min(sj + BLOCK_SIZE, columns);

                                for (int i = si; i < iMax; i++){
                                    for (int k = sk; k < kMax; k++){
                                        for (int j = sj; j < jMax; j++){
                                            result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
                                        }
                                    }
                                }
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
            throw new IllegalStateException("Умножение матриц было прервано.", exception);
        }catch(ExecutionException exception){ // Передаёт ошибку из рабочего потока
            throw new IllegalStateException("Ошибка рабочего потока при умножении матриц.", exception.getCause());
        }finally{ // Останавливает пул потоков после вычисления
            executor.shutdownNow();
        }

        return result;
    }

    static double[][] randomMatrix(int n){
        double[][] m = new double[n][n];
        Random r = new Random(1);
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                m[i][j] = r.nextDouble();
        return m;
    }

    private static void checkResult(double[][] expected, double[][] actual){
        for (int i = 0; i < expected.length; i++){
            for (int j = 0; j < expected[i].length; j++){
                if (!Double.isFinite(actual[i][j]) || Math.abs(expected[i][j] - actual[i][j]) > 1e-9){
                    throw new IllegalStateException("Результаты различаются в элементе [" + i + "][" + j + "]");
                }
            }
        }
    }

    private static void compare(double[][] firstMatrix, double[][] secondMatrix){
        int size = firstMatrix.length;
        int maxThreads = Math.min(Runtime.getRuntime().availableProcessors(), size);
        System.out.printf("Матрицы: %d × %d%n", size, size);

        long start = System.nanoTime();
        double[][] expected = multiply(firstMatrix, secondMatrix);
        double sequentialSeconds = (System.nanoTime() - start) / 1e9;
        System.out.printf(Locale.ROOT, "Однопоточная: %.4f с%n", sequentialSeconds);
        System.out.printf("%7s %18s%n", "Потоки", "Многопоточная, с");

        int bestThreads = 1;
        double bestSeconds = Double.POSITIVE_INFINITY;
        for (int threads = 1; threads <= maxThreads; threads++){
            start = System.nanoTime();
            double[][] actual = multiplyParallel(firstMatrix, secondMatrix, threads);
            double parallelSeconds = (System.nanoTime() - start) / 1e9;
            checkResult(expected, actual); // Проверка выполняется вне замера
            System.out.printf(Locale.ROOT, "%7d %18.4f%n", threads, parallelSeconds);
            if (parallelSeconds < bestSeconds){
                bestSeconds = parallelSeconds;
                bestThreads = threads;
            }
        }
        System.out.printf(Locale.ROOT, "Лучший вариант: %d потоков, ускорение %.2f раза%n%n", bestThreads, sequentialSeconds / bestSeconds);
    }

    public static void main(String[] args){
        for (int n : new int[]{100, 300, 500, 1000}){
            double[][] fst = randomMatrix(n);
            double[][] snd = randomMatrix(n);
            compare(fst, snd);
        }
    }
}
