import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public class MatrixMultPar {
	private static final int OPTIMAL_THREADS = 13;
	private static final int RUNS = 5;

	public static double[][] multiplyOptimized(double[][] firstMatrix, double[][] secondMatrix) {
		double[][] resMatrix = createResult(firstMatrix, secondMatrix);
		for (int row = 0; row < resMatrix.length; ++row) {
			multiplyRow(firstMatrix[row], secondMatrix, resMatrix[row]);
		}
		return resMatrix;
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		int available = Runtime.getRuntime().availableProcessors();
		return multiplyParallel(firstMatrix, secondMatrix, Math.min(OPTIMAL_THREADS, available));
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
		if (threads < 1) {
			throw new IllegalArgumentException("Thread count must be positive");
		}
		double[][] resMatrix = createResult(firstMatrix, secondMatrix);
		int workers = Math.min(threads, resMatrix.length);
		if (workers == 0 || cols(resMatrix) == 0) {
			return resMatrix;
		}

		AtomicInteger nextRow = new AtomicInteger();
		try (var pool = Executors.newFixedThreadPool(workers)) {
			var tasks = new ArrayList<Future<?>>();
			for (int worker = 0; worker < workers; ++worker) {
				tasks.add(pool.submit(() -> {
					int row;
					while ((row = nextRow.getAndIncrement()) < resMatrix.length) {
						multiplyRow(firstMatrix[row], secondMatrix, resMatrix[row]);
					}
				}));
			}
			for (var task : tasks) {
				task.get();
			}
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Multiplication interrupted", exception);
		} catch (ExecutionException exception) {
			throw new IllegalStateException("Multiplication failed", exception.getCause());
		}
		return resMatrix;
	}

	private static void multiplyRow(double[] aRow, double[][] secondMatrix, double[] resRow) {
		for (int index = 0; index < aRow.length; ++index) {
			double air = aRow[index];
			double[] bRow = secondMatrix[index];
			for (int col = 0; col < resRow.length; ++col) {
				resRow[col] += air * bRow[col];
			}
		}
	}

	private static double[][] createResult(double[][] firstMatrix, double[][] secondMatrix) {
		if (!isRectangle(firstMatrix) || !isRectangle(secondMatrix) || cols(firstMatrix) != secondMatrix.length) {
			throw new ArithmeticException("Matrices " + getStrDimension(firstMatrix) + " and "
					+ getStrDimension(secondMatrix) + " are not compatible");
		}
		return new double[firstMatrix.length][cols(secondMatrix)];
	}

	private static int cols(double[][] matrix) {
		return matrix.length == 0 ? 0 : matrix[0].length;
	}

	private static boolean isRectangle(double[][] matrix) {
		int columns = cols(matrix);
		for (double[] row : matrix) {
			if (row.length != columns) {
				return false;
			}
		}
		return true;
	}

	private static String getStrDimension(double[][] matrix) {
		return "(" + matrix.length + "X" + cols(matrix) + ")";
	}

	private static double[][] randomMatrix(int size, Random random) {
		double[][] matrix = new double[size][size];
		for (double[] row : matrix) {
			for (int col = 0; col < size; ++col) {
				row[col] = random.nextDouble();
			}
		}
		return matrix;
	}

	private static void warmup() {
		Random random = new Random(67);
		double[][] first = randomMatrix(250, random);
		double[][] second = randomMatrix(250, random);
		for (int run = 0; run < 20; ++run) {
			multiplyOptimized(first, second);
			multiplyParallel(first, second);
		}
	}

	private static void benchmark(int size, Random random) {
		double[][] first = randomMatrix(size, random);
		double[][] second = randomMatrix(size, random);
		double[][] expected = multiplyOptimized(first, second);
		int maxThreads = Runtime.getRuntime().availableProcessors();
		double[][] times = new double[maxThreads + 1][RUNS];
		var order = new ArrayList<Integer>();
		for (int threads = 1; threads <= maxThreads; ++threads) {
			order.add(threads);
		}

		for (int run = 0; run < RUNS; ++run) {
			Collections.shuffle(order, random);
			for (int threads : order) {
				long start = System.nanoTime();
				double[][] result = threads == 1
						? multiplyOptimized(first, second)
						: multiplyParallel(first, second, threads);
				times[threads][run] = (System.nanoTime() - start) / 1_000_000.0;
				if (!Arrays.deepEquals(expected, result)) {
					throw new AssertionError("Wrong result with " + threads + " threads");
				}
			}
		}

		System.out.printf("Size: %s%n", getStrDimension(first));
		System.out.printf("%8s %14s %12s%n", "Threads", "Median, ms", "Speedup");
		int best = 1;
		for (int threads = 1; threads <= maxThreads; ++threads) {
			Arrays.sort(times[threads]);
			double millis = times[threads][RUNS / 2];
			if (millis < times[best][RUNS / 2]) {
				best = threads;
			}
			System.out.printf("%8d %14.3f %11.2fx%n", threads, millis, times[1][RUNS / 2] / millis);
		}
		System.out.printf("Best thread count: %d%n%n", best);
	}

	public static void main(String[] args) {
		warmup();
		Random random = new Random(67);
		for (int size : new int[]{750, 1000}) {
			benchmark(size, random);
		}
	}
}
