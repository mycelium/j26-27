import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.function.IntFunction;

public class MatrixMultPar {
	private static final ForkJoinPool DEFAULT_POOL = new ForkJoinPool(
			Integer.getInteger("matrix.threads", Runtime.getRuntime().availableProcessors()));
	private static volatile double[][] benchmarkResult;

	private static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
		if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0) {
			throw new IllegalArgumentException("Matrix is empty");
		}

		if (firstMatrix[0].length != secondMatrix.length) {
			throw new IllegalArgumentException("The matrices cannot be multiplied. The number of columns in the first matrix must match the number of rows in the second matrix");
		}

		double[][] resultMatrix = new double[firstMatrix.length][secondMatrix[0].length];

		for (int i = 0; i < firstMatrix.length; i++) {
			for (int j = 0; j < secondMatrix[0].length; j++) {
				for (int k = 0; k < firstMatrix[0].length; k++) {
					resultMatrix[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
				}
			}
		}

		return resultMatrix;
	}

	private static double[][] multiplyCyclePermutation(double[][] firstMatrix, double[][] secondMatrix) {
		if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0) {
			throw new IllegalArgumentException("Matrix is empty");
		}

		if (firstMatrix[0].length != secondMatrix.length) {
			throw new IllegalArgumentException("The matrices cannot be multiplied. The number of columns in the first matrix must match the number of rows in the second matrix");
		}

		double[][] resultMatrix = new double[firstMatrix.length][secondMatrix[0].length];

		for (int i = 0; i < firstMatrix.length; i++) {
			for (int k = 0; k < firstMatrix[0].length; k++) {
				double tempVal = firstMatrix[i][k];
				for (int j = 0; j < secondMatrix[0].length; j++) {
					resultMatrix[i][j] += tempVal * secondMatrix[k][j];
				}
			}
		}

		return resultMatrix;
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		return multiplyParallel(firstMatrix, secondMatrix, DEFAULT_POOL);
	}

	private static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, ForkJoinPool pool) {
		if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0) {
			throw new IllegalArgumentException("Matrix is empty");
		}

		if (firstMatrix[0].length != secondMatrix.length) {
			throw new IllegalArgumentException("The matrices cannot be multiplied. The number of columns in the first matrix must match the number of rows in the second matrix");
		}

		double[][] resultMatrix = new double[firstMatrix.length][secondMatrix[0].length];
		int workerCount = Math.min(firstMatrix.length, pool.getParallelism());
		CompletableFuture<?>[] tasks = new CompletableFuture<?>[workerCount];

		for (int worker = 0; worker < workerCount; worker++) {
			int startRow = (int) ((long) firstMatrix.length * worker / workerCount);
			int endRow = (int) ((long) firstMatrix.length * (worker + 1) / workerCount);

			tasks[worker] = CompletableFuture.runAsync(() -> {
				for (int i = startRow; i < endRow; i++) {
					for (int j = 0; j < secondMatrix[0].length; j++) {
						for (int k = 0; k < firstMatrix[0].length; k++) {
							resultMatrix[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
						}
					}
				}
			}, pool);
		}

		CompletableFuture.allOf(tasks).join();
		return resultMatrix;
	}

	private static double[][] multiplyParallelCyclePermutation(double[][] firstMatrix, double[][] secondMatrix,
	                                                           ForkJoinPool pool) {
		if (firstMatrix == null || secondMatrix == null || firstMatrix.length == 0 || secondMatrix.length == 0) {
			throw new IllegalArgumentException("Matrix is empty");
		}

		if (firstMatrix[0].length != secondMatrix.length) {
			throw new IllegalArgumentException("The matrices cannot be multiplied. The number of columns in the first matrix must match the number of rows in the second matrix");
		}

		double[][] resultMatrix = new double[firstMatrix.length][secondMatrix[0].length];
		int workerCount = Math.min(firstMatrix.length, pool.getParallelism());
		CompletableFuture<?>[] tasks = new CompletableFuture<?>[workerCount];

		for (int worker = 0; worker < workerCount; worker++) {
			int startRow = (int) ((long) firstMatrix.length * worker / workerCount);
			int endRow = (int) ((long) firstMatrix.length * (worker + 1) / workerCount);

			tasks[worker] = CompletableFuture.runAsync(() -> {
				for (int i = startRow; i < endRow; i++) {
					for (int k = 0; k < firstMatrix[0].length; k++) {
						double tempVal = firstMatrix[i][k];
						for (int j = 0; j < secondMatrix[0].length; j++) {
							resultMatrix[i][j] += tempVal * secondMatrix[k][j];
						}
					}
				}
			}, pool);
		}

		CompletableFuture.allOf(tasks).join();
		return resultMatrix;
	}

	private static double[][] randomMatrix(int size, Random random) {
		double[][] matrix = new double[size][size];
		for (double[] row : matrix) {
			for (int j = 0; j < row.length; j++) {
				row[j] = 1 + 9 * random.nextDouble();
			}
		}
		return matrix;
	}

	private static void benchmark(String loopOrder, int maxWorkers, IntFunction<double[][]> multiply) {
		int warmupRounds = 4;
		int measurementRounds = 9;
		int configurations = maxWorkers + 1;
		long[][] times = new long[configurations][measurementRounds];
		System.out.println("\nLoop order: " + loopOrder);

		for (int round = -warmupRounds; round < measurementRounds; round++) {
			for (int position = 0; position < configurations; position++) {
				int workers = Math.floorMod(position + round, configurations);
				long startTime = System.nanoTime();
				double[][] result = multiply.apply(workers);
				long elapsed = System.nanoTime() - startTime;
				benchmarkResult = result;
				if (round >= 0) {
					times[workers][round] = elapsed;
				}
			}
		}
		benchmarkResult = null;

		for (long[] samples : times) {
			Arrays.sort(samples);
		}
		long sequentialMedian = times[0][measurementRounds / 2];
		System.out.printf("%10s %12s %12s %12s %10s%n", "Workers", "Median (ms)", "Min (ms)", "Max (ms)", "Speedup");
		for (int workers = 0; workers <= maxWorkers; workers++) {
			long[] samples = times[workers];
			long median = samples[measurementRounds / 2];
			System.out.printf(Locale.ROOT, "%10s %12.2f %12.2f %12.2f %9.2fx%n",
					workers == 0 ? "sequential" : Integer.toString(workers), median / 1e6,
					samples[0] / 1e6, samples[measurementRounds - 1] / 1e6, (double) sequentialMedian / median);
		}
	}

	public static void main(String[] args) {
		int size = 1_000;
		int maxWorkers = Math.min(size, Runtime.getRuntime().availableProcessors());
		Random random = new Random(42);
		double[][] firstMatrix = randomMatrix(size, random);
		double[][] secondMatrix = randomMatrix(size, random);
		System.out.printf("Matrices: %d x %d. Parallel worker counts: 1 to %d.%n", size, size, maxWorkers);

		ForkJoinPool[] pools = new ForkJoinPool[maxWorkers + 1];
		for (int workers = 1; workers <= maxWorkers; workers++) {
			pools[workers] = new ForkJoinPool(workers);
		}

		try {
			benchmark("i-j-k", maxWorkers, workers -> workers == 0
					? multiply(firstMatrix, secondMatrix)
					: multiplyParallel(firstMatrix, secondMatrix, pools[workers]));
			benchmark("i-k-j", maxWorkers, workers -> workers == 0
					? multiplyCyclePermutation(firstMatrix, secondMatrix)
					: multiplyParallelCyclePermutation(firstMatrix, secondMatrix, pools[workers]));
		} finally {
			for (int workers = 1; workers <= maxWorkers; workers++) {
				pools[workers].shutdown();
			}
		}
	}
}
