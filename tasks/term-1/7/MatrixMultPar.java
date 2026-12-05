import java.util.Arrays;

public class MatrixMultPar {

	private static final int THREADS = Runtime.getRuntime().availableProcessors();

	public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
		if (firstMatrix.length == 0 || secondMatrix.length == 0) {
			return new double[0][0];
		}

		int rowsA = firstMatrix.length;
		int colsA = firstMatrix[0].length;
		int colsB = secondMatrix[0].length;

		if (colsA != secondMatrix.length) {
			return new double[0][0];
		}

		double[][] result = new double[rowsA][colsB];

		for (int i = 0; i < rowsA; i++) {
			for (int k = 0; k < colsA; k++) {
				double temp = firstMatrix[i][k];
				for (int j = 0; j < colsB; j++) {
					result[i][j] += temp * secondMatrix[k][j];
				}
			}
		}
		return result;
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
		if (firstMatrix.length == 0 || secondMatrix.length == 0) {
			return new double[0][0];
		}

		int rowsA = firstMatrix.length;
		int colsA = firstMatrix[0].length;
		int colsB = secondMatrix[0].length;

		if (colsA != secondMatrix.length) {
			return new double[0][0];
		}

		double[][] result = new double[rowsA][colsB];

		// не создаём больше потоков, чем строк
		int threadCount = Math.min(THREADS, rowsA);
		Thread[] workers = new Thread[threadCount];

		for (int t = 0; t < threadCount; t++) {
			final int startRow = (int) ((long) t * rowsA / threadCount);
			final int endRow   = (int) ((long) (t + 1) * rowsA / threadCount);

			workers[t] = new Thread(() -> {
				for (int i = startRow; i < endRow; i++) {
					for (int k = 0; k < colsA; k++) {
						double temp = firstMatrix[i][k];
						for (int j = 0; j < colsB; j++) {
							result[i][j] += temp * secondMatrix[k][j];
						}
					}
				}
			});
			workers[t].start();
		}

		try {
			for (Thread worker : workers) {
				worker.join();
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Умножение прервано", e);
		}

		return result;
	}

	public static void main(String[] args) {
		if (args.length > 1) {
			throw new IllegalArgumentException("Укажи только размер матрицы");
		}

		int n = args.length == 0 ? 1600 : Integer.parseInt(args[0]);
		if (n <= 0) {
			throw new IllegalArgumentException("Размер матрицы должен быть больше нуля");
		}

		double[][] a = new double[n][n];
		double[][] b = new double[n][n];

		for (int i = 0; i < n; i++) {
			for (int j = 0; j < n; j++) {
				a[i][j] = i + 2.0 * j;
				b[i][j] = 2.0 * i - j;
			}
		}

		multiply(a, b);
		multiplyParallel(a, b);

		long start = System.nanoTime();
		double[][] expected = multiply(a, b);
		double sequentialMs = (System.nanoTime() - start) / 1_000_000.0;

		start = System.nanoTime();
		double[][] result = multiplyParallel(a, b);
		double parallelMs = (System.nanoTime() - start) / 1_000_000.0;

		if (!Arrays.deepEquals(expected, result)) {
			throw new IllegalStateException("Результат параллельного умножения отличается от однопоточного");
		}

		System.out.printf("Размер: %d x %d%n", n, n);
		System.out.printf("Лаба 1 (1 поток): %.1f мс%n", sequentialMs);
		System.out.printf("Потоков: %d, время: %.1f мс (ускорение %.2fx)%n",
				Math.min(THREADS, n), parallelMs, sequentialMs / parallelMs);
	}
}