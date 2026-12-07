import java.util.ArrayList;
import java.util.List;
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
