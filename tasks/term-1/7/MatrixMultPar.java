import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;

public class MatrixMultPar {

	// Обычное последовательное умножение из 1-ой лабораторной
	public static double[][] multiply(
			double[][] firstMatrix,
			double[][] secondMatrix
	) {
		checkMatrices(firstMatrix, secondMatrix);

		int rows = firstMatrix.length;
		int commonSize = firstMatrix[0].length;
		int columns = secondMatrix[0].length;

		double[][] result = new double[rows][columns];

		for (int i = 0; i < rows; i++) {
			for (int j = 0; j < columns; j++) {
				double sum = 0.0;

				for (int k = 0; k < commonSize; k++) {
					sum += firstMatrix[i][k] * secondMatrix[k][j];
				}

				result[i][j] = sum;
			}
		}

		return result;
	}

	// Оптимизированное последовательное умножение из 1-ой лабораторной
	public static double[][] multiplyOptimized(
			double[][] firstMatrix,
			double[][] secondMatrix
	) {
		checkMatrices(firstMatrix, secondMatrix);

		int rows = firstMatrix.length;
		int commonSize = firstMatrix[0].length;
		int columns = secondMatrix[0].length;

		double[][] result = new double[rows][columns];

		for (int i = 0; i < rows; i++) {
			double[] firstRow = firstMatrix[i];
			double[] resultRow = result[i];

			for (int k = 0; k < commonSize; k++) {
				double value = firstRow[k];

				if (value != 0.0) {
					double[] secondRow = secondMatrix[k];

					for (int j = 0; j < columns; j++) {
						resultRow[j] += value * secondRow[j];
					}
				}
			}
		}

		return result;
	}

	// Многопоточное умножение с количеством потоков по умолчанию.
	public static double[][] multiplyParallel(
			double[][] firstMatrix,
			double[][] secondMatrix
	) {
		return multiplyParallel(
				firstMatrix,
				secondMatrix,
				Runtime.getRuntime().availableProcessors()
		);
	}

	// Многопоточное умножение с заданным количеством потоков.
	public static double[][] multiplyParallel(
			double[][] firstMatrix,
			double[][] secondMatrix,
			int threadCount
	) {
		checkMatrices(firstMatrix, secondMatrix);

		if (threadCount < 1) {
			throw new IllegalArgumentException(
					"Количество потоков должно быть положительным"
			);
		}

		int rows = firstMatrix.length;
		int commonSize = firstMatrix[0].length;
		int columns = secondMatrix[0].length;

		double[][] result = new double[rows][columns];

		int actualThreads = Math.min(threadCount, rows);

		ExecutorService executor =
				Executors.newFixedThreadPool(actualThreads);

		List<Future<?>> futures = new ArrayList<>();

		int rowsPerThread =
				(rows + actualThreads - 1) / actualThreads;

		try {
			for (int thread = 0; thread < actualThreads; thread++) {
				int startRow = thread * rowsPerThread;
				int endRow = Math.min(
						startRow + rowsPerThread,
						rows
				);

				if (startRow >= endRow) {
					break;
				}

				futures.add(executor.submit(() -> {
					for (int i = startRow; i < endRow; i++) {
						for (int k = 0; k < commonSize; k++) {
							if (firstMatrix[i][k] != 0) {
								for (int j = 0; j < columns; j++) {
									result[i][j] += firstMatrix[i][k] * secondMatrix[k][j];
								}
							}
						}
					}
				}));
			}

			for (Future<?> future : futures) {
				future.get();
			}

		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(
					"Вычисление было прервано", e
			);

		} catch (ExecutionException e) {
			throw new IllegalStateException(
					"Ошибка при умножении матриц",
					e.getCause()
			);

		} finally {
			executor.shutdown();
		}

		return result;
	}

	// Проверка матриц.
	private static void checkMatrices(
			double[][] firstMatrix,
			double[][] secondMatrix
	) {
		if (firstMatrix == null || secondMatrix == null) {
			throw new IllegalArgumentException(
					"Матрицы не должны быть null"
			);
		}

		if (firstMatrix.length == 0 || secondMatrix.length == 0) {
			throw new IllegalArgumentException(
					"Матрицы не должны быть пустыми"
			);
		}

		int firstColumns = validateRectangular(
				firstMatrix, "Первая"
		);

		int secondColumns = validateRectangular(
				secondMatrix, "Вторая"
		);

		if (firstColumns != secondMatrix.length) {
			throw new IllegalArgumentException(
					"Несовместимые размеры матриц"
			);
		}
	}

	private static int validateRectangular(
			double[][] matrix,
			String name
	) {
		int columns = -1;

		for (int i = 0; i < matrix.length; i++) {
			if (matrix[i] == null) {
				throw new IllegalArgumentException(
						name + " матрица: строка " + i + " равна null"
				);
			}

			if (columns == -1) {
				columns = matrix[i].length;

				if (columns == 0) {
					throw new IllegalArgumentException(
							name + " матрица содержит пустые строки"
					);
				}
			} else if (matrix[i].length != columns) {
				throw new IllegalArgumentException(
						name + " матрица не является прямоугольной"
				);
			}
		}

		return columns;
	}

	// Генерация матрицы случайными числами.
	private static double[][] generate(
			int rows,
			int columns,
			long seed
	) {
		Random random = new Random(seed);
		double[][] matrix = new double[rows][columns];

		for (int i = 0; i < rows; i++) {
			for (int j = 0; j < columns; j++) {
				matrix[i][j] = random.nextDouble() * 2.0 - 1.0;
			}
		}

		return matrix;
	}

	// Измерение времени выполнения.
	private static double measureMs(
			MatrixOperation operation,
			double[][] firstMatrix,
			double[][] secondMatrix,
			int repetitions
	) {
		// Прогрев.
		operation.apply(firstMatrix, secondMatrix);

		long bestTime = Long.MAX_VALUE;

		for (int i = 0; i < repetitions; i++) {
			long start = System.nanoTime();

			operation.apply(firstMatrix, secondMatrix);

			long elapsed = System.nanoTime() - start;

			bestTime = Math.min(bestTime, elapsed);
		}

		return bestTime / 1_000_000.0;
	}

	@FunctionalInterface
	interface MatrixOperation {
		double[][] apply(double[][] first, double[][] second);
	}

	// Проверка совпадения результатов.
	private static boolean verify(
			double[][] expected,
			double[][] actual,
			double epsilon
	) {
		if (expected.length != actual.length) {
			return false;
		}

		for (int i = 0; i < expected.length; i++) {
			if (expected[i].length != actual[i].length) {
				return false;
			}

			for (int j = 0; j < expected[i].length; j++) {
				if (Math.abs(expected[i][j] - actual[i][j]) > epsilon) {
					System.err.printf(
							"Ошибка [%d][%d]: %.10f != %.10f%n",
							i, j, expected[i][j], actual[i][j]
					);
					return false;
				}
			}
		}

		return true;
	}

	public static void main(String[] args) {
		int[] sizes = {200, 400, 600, 800, 1000, 1200};

		int availableProcessors =
				Runtime.getRuntime().availableProcessors();

		int[] threadCounts = {
				1, 2, 4, 8, availableProcessors
		};

		// Удаляем повторяющиеся значения.
		threadCounts = java.util.Arrays.stream(threadCounts)
				.distinct()
				.sorted()
				.toArray();

		System.out.println(
				"Доступно логических процессоров: "
						+ availableProcessors
		);

		System.out.println("\nСравнение последовательных алгоритмов:");

		System.out.printf(
				"%-8s %-16s %-18s %-10s%n",
				"Размер", "Naive (ms)",
				"Optimized (ms)", "Verify"
		);

		System.out.println("-".repeat(60));

		for (int size : sizes) {
			double[][] first = generate(size, size, 42L);
			double[][] second = generate(size, size, 43L);

			double[][] expected = multiply(first, second);

			int repetitions = size <= 400 ? 3 : 2;

			double naiveTime = measureMs(
					MatrixMultPar::multiply,
					first, second, repetitions
			);

			double optimizedTime = measureMs(
					MatrixMultPar::multiplyOptimized,
					first, second, repetitions
			);

			double[][] optimizedResult =
					multiplyOptimized(first, second);

			System.out.printf(
					"%-8d %-16.2f %-18.2f %-10s%n",
					size,
					naiveTime,
					optimizedTime,
					verify(expected, optimizedResult, 1e-9)
							? "OK" : "FAIL"
			);
		}

		System.out.println("\nПодбор количества потоков:");

		for (int size : sizes) {
			double[][] first = generate(size, size, 42L);
			double[][] second = generate(size, size, 43L);

			double[][] expected = multiplyOptimized(first, second);

			int repetitions = size <= 400 ? 3 : 2;

			System.out.println("\nРазмер матриц: "
					+ size + " x " + size);

			System.out.printf(
					"%-12s %-16s %-12s %-10s%n",
					"Потоки", "Время (ms)",
					"Ускорение", "Проверка"
			);

			double bestTime = Double.MAX_VALUE;
			int bestThreads = 1;

			double sequentialTime = measureMs(
					MatrixMultPar::multiplyOptimized,
					first, second, repetitions
			);

			for (int threads : threadCounts) {
				final int currentThreads = threads;

				double parallelTime = measureMs(
						(a, b) -> multiplyParallel(
								a, b, currentThreads
						),
						first, second, repetitions
				);

				double[][] parallelResult =
						multiplyParallel(first, second, threads);

				boolean correct = verify(
						expected, parallelResult, 1e-9
				);

				double speedup = sequentialTime / parallelTime;

				System.out.printf(
						"%-12d %-16.2f %-12.2f %-10s%n",
						threads,
						parallelTime,
						speedup,
						correct ? "OK" : "FAIL"
				);

				if (correct && parallelTime < bestTime) {
					bestTime = parallelTime;
					bestThreads = threads;
				}
			}

			System.out.println(
					"Лучший результат: " + bestThreads
							+ " потоков, " + bestTime + " ms"
			);
		}
	}
}
