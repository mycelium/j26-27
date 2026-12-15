import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		return multiplyParallel(firstMatrix, secondMatrix,
				Math.min(firstMatrix.length, Math.min(11, Runtime.getRuntime().availableProcessors())));
	}

	private static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int workers) {
		if (firstMatrix.length == 0 || secondMatrix.length == 0
				|| firstMatrix[0].length != secondMatrix.length || secondMatrix[0].length == 0) {
			throw new IllegalArgumentException("Incorrect size of matrices");
		}
		int rows = firstMatrix.length;
		int inner = secondMatrix.length;
		int columns = secondMatrix[0].length;
		for (double[] row : firstMatrix) {
			if (row.length != inner) throw new IllegalArgumentException("First matrix must be rectangular");
		}
		for (double[] row : secondMatrix) {
			if (row.length != columns) throw new IllegalArgumentException("Second matrix must be rectangular");
		}

		double[][] result = new double[rows][columns];
		ExecutorService executor = Executors.newFixedThreadPool(workers);
		List<Future<?>> tasks = new ArrayList<>(workers);
		try {
			int rowsPerWorker = (rows + workers - 1) / workers;
			for (int worker = 0; worker < workers; worker++) {
				final int start = worker * rowsPerWorker;
				final int end = Math.min(rows, start + rowsPerWorker);
				if (start < end) {
					tasks.add(executor.submit(() -> {
						for (int i = start; i < end; i++) {
							for (int k = 0; k < inner; k++) {
								double value = firstMatrix[i][k];
								for (int j = 0; j < columns; j++) result[i][j] += value * secondMatrix[k][j];
							}
						}
					}));
				}
			}
			for (Future<?> task : tasks) task.get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Matrix multiplication was interrupted", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Matrix multiplication failed", e.getCause());
		} finally {
			executor.shutdown();
		}
		return result;
	}

	public static void main(String[] args) {
		int size = 1000;
		double[][] first = new double[size][size];
		double[][] second = new double[size][size];
		for (int i = 0; i < size; i++) {
			for (int j = 0; j < size; j++) {
				first[i][j] = (i + j) % 10;
				second[i][j] = (i - j) % 10;
			}
		}
		int cores = Runtime.getRuntime().availableProcessors();
		long[][] times = new long[cores + 1][5];
		for (int run = -1; run < 5; run++) {
			for (int i = 0; i <= cores; i++) {
				int threads = run % 2 == 0 ? i : cores - i;
				if (threads == 0) System.out.print("Lab 1 (ns): ");
				long start = System.nanoTime();
				if (threads == 0) MatrixMult.multiply(first, second);
				else multiplyParallel(first, second, threads);
				if (run >= 0) times[threads][run] = System.nanoTime() - start;
			}
		}
		for (int i = 0; i <= cores; i++) {
			Arrays.sort(times[i]);
			String name = i == 0 ? "Lab 1" : "Threads " + i;
			System.out.printf("%s: %.2f ms%n", name, times[i][2] / 1e6);
		}
	}
}
