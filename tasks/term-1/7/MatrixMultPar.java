import java.util.Arrays;

/* Original class name is already used in lab 1.
public class MatrixMult {
*/
public class MatrixMultPar {
	private static final int THREADS = 12;

	public static void main(String[] args) {
		double[][] small = MatrixMult.randomMatrix(250, 250);
		for (int i = 0; i < 5; i++) {
			MatrixMult.multiply(small, small);
			multiplyParallel(small, small);
		}
		for (int size : new int[]{1000, 1500}) {
			double[][] a = MatrixMult.randomMatrix(size, size);
			double[][] b = MatrixMult.randomMatrix(size, size);
			double[][] expected = MatrixMult.multiply(a, b);
			for (int count : new int[]{0, 1, 2, 4, 6, 8, 10, 12}) {
				long[] times = new long[5];
				for (int i = 0; i < times.length; i++) {
					long start = System.nanoTime();
					double[][] result = count == 0 ? MatrixMult.multiply(a, b) : multiplyParallel(a, b, count);
					times[i] = System.nanoTime() - start;
					if (!MatrixMult.almostEqual(expected, result)) {
						throw new AssertionError("Wrong result");
					}
				}
				Arrays.sort(times);
				System.out.printf("%d, %s: %.2f ms%n", size, count == 0 ? "lab 1" : count, times[2] / 1e6);
			}
		}
	}

	public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix){
		return multiplyParallel(firstMatrix, secondMatrix, THREADS);
		/* Original stub
		return new double[1][1];
		*/
	}

	static double[][] multiplyParallel(double[][] a, double[][] b, int count) {
		MatrixMult.checkSizes(a, b);
		double[][] result = new double[a.length][];
		Thread[] threads = new Thread[Math.min(count, a.length)];
		for (int i = 0; i < threads.length; i++) {
			int from = i * a.length / threads.length;
			int to = (i + 1) * a.length / threads.length;
			threads[i] = new Thread(() -> {
				double[][] rows = Arrays.copyOfRange(a, from, to);
				double[][] part = MatrixMult.multiply(rows, b);
				System.arraycopy(part, 0, result, from, part.length);
			});
			threads[i].start();
		}
		for (Thread thread : threads) {
			try {
				thread.join();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException(e);
			}
		}
		return result;
	}
}
