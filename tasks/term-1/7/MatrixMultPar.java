import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;

public class MatrixMultPar {
	private static final int DEFAULT_THREADS = 16;
	private static final int WARMUP_RUNS = 2;
	private static final int MEASURE_RUNS = 5;
	private static volatile double[][] benchmarkResult;

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		int threads = Math.min(DEFAULT_THREADS, Runtime.getRuntime().availableProcessors());
		return multiplyParallel(firstMatrix, secondMatrix, threads);
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
		if (threads < 1) {
			throw new IllegalArgumentException("Thread count must be positive.");
		}
		int innerSize = columnCount(firstMatrix);
		int secondCols = columnCount(secondMatrix);
		if (innerSize != secondMatrix.length) {
			throw new IllegalArgumentException("Columns of the first matrix must match rows of the second.");
		}

		int rows = firstMatrix.length;
		int workers = Math.min(threads, rows);
		double[][] result = new double[rows][secondCols];
		List<Callable<Void>> tasks = new ArrayList<>(workers);
		for (int worker = 0; worker < workers; worker++) {
			int from = (int) ((long) worker * rows / workers);
			int to = (int) ((long) (worker + 1) * rows / workers);
			tasks.add(() -> {
				for (int i = from; i < to; i++) {
					if (Thread.currentThread().isInterrupted()) {
						throw new InterruptedException("Matrix worker interrupted.");
					}
					for (int k = 0; k < innerSize; k++) {
						double firstValue = firstMatrix[i][k];
						for (int j = 0; j < secondCols; j++) {
							result[i][j] += firstValue * secondMatrix[k][j];
						}
					}
				}
				return null;
			});
		}

		var pool = Executors.newFixedThreadPool(workers);
		try {
			for (var future : pool.invokeAll(tasks)) {
				future.get();
			}
			return result;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Matrix multiplication interrupted.", e);
		} catch (ExecutionException e) {
			throw new IllegalStateException("Matrix worker failed.", e.getCause());
		} finally {
			pool.shutdown();
		}
	}

	private static int columnCount(double[][] matrix) {
		if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
			throw new IllegalArgumentException("Matrix must be non-empty.");
		}
		int columns = matrix[0].length;
		for (double[] row : matrix) {
			if (row == null || row.length != columns) {
				throw new IllegalArgumentException("Matrix must be rectangular.");
			}
		}
		return columns;
	}

	public static void main(String[] args) {
		if (args.length != 0 && args.length != 3) {
			System.err.println("Usage: java MatrixMultPar [rows inner-size columns]");
			return;
		}
		int rows = args.length == 0 ? 800 : Integer.parseInt(args[0]);
		int innerSize = args.length == 0 ? 700 : Integer.parseInt(args[1]);
		int columns = args.length == 0 ? 800 : Integer.parseInt(args[2]);
		if (rows < 1 || innerSize < 1 || columns < 1) {
			throw new IllegalArgumentException("Matrix dimensions must be positive.");
		}

		var random = new Random(42);
		double[][] first = randomMatrix(rows, innerSize, random);
		double[][] second = randomMatrix(innerSize, columns, random);
		int processors = Runtime.getRuntime().availableProcessors();
		int maxThreads = Math.min(processors, rows);
		System.out.printf("Matrices: %d x %d and %d x %d; logical processors: %d%n",
				rows, innerSize, innerSize, columns, processors);

		double[][] expected = MatrixMult.multiply(first, second);
		int variants = maxThreads + 2;
		for (int run = 0; run < WARMUP_RUNS; run++) {
			for (int variant = 0; variant < variants; variant++) {
				if (!Arrays.deepEquals(expected, multiplyVariant(first, second, variant))) {
					throw new IllegalStateException("Unexpected multiplication result for variant " + variant);
				}
			}
		}
		System.out.println("Correctness: all results match lab 1.");

		long[][] times = new long[variants][MEASURE_RUNS];
		for (int run = 0; run < MEASURE_RUNS; run++) {
			// Change the starting variant so they do not always run in the same order.
			int firstVariant = run * variants / MEASURE_RUNS;
			for (int offset = 0; offset < variants; offset++) {
				int variant = (firstVariant + offset) % variants;
				long start = System.nanoTime();
				benchmarkResult = multiplyVariant(first, second, variant);
				times[variant][run] = System.nanoTime() - start;
			}
		}
		for (long[] samples : times) {
			Arrays.sort(samples);
		}

		int middle = MEASURE_RUNS / 2;
		long optimized = times[1][middle];
		int bestThreads = 1;
		System.out.printf("Median of %d runs (after %d warmup runs):%n", MEASURE_RUNS, WARMUP_RUNS);
		System.out.printf(Locale.ROOT, "Lab 1 multiply:          %8.2f ms%n", times[0][middle] / 1e6);
		System.out.printf(Locale.ROOT, "Lab 1 multiplyOptimized: %8.2f ms%n", optimized / 1e6);
		for (int threads = 1; threads <= maxThreads; threads++) {
			long median = times[threads + 1][middle];
			if (median < times[bestThreads + 1][middle]) {
				bestThreads = threads;
			}
			System.out.printf(Locale.ROOT, "Parallel (%2d threads):   %8.2f ms  (%.2fx vs optimized)%n",
					threads, median / 1e6, (double) optimized / median);
		}
		System.out.println("Fastest parallel variant: " + bestThreads + " thread(s).");
	}

	private static double[][] multiplyVariant(double[][] first, double[][] second, int variant) {
		return switch (variant) {
			case 0 -> MatrixMult.multiply(first, second);
			case 1 -> MatrixMult.multiplyOptimized(first, second);
			default -> multiplyParallel(first, second, variant - 1);
		};
	}

	private static double[][] randomMatrix(int rows, int columns, Random random) {
		double[][] matrix = new double[rows][columns];
		for (double[] row : matrix) {
			for (int j = 0; j < columns; j++) {
				row[j] = random.nextDouble();
			}
		}
		return matrix;
	}
}
