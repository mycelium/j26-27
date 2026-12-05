import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {
    private static final int PREFERRED_THREADS = 7;
    private static volatile double[][] lastResult;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        // 7 worked well in the benchmarks on my mac
        int threads = Math.min(PREFERRED_THREADS, Runtime.getRuntime().availableProcessors());
        return multiplyParallel(firstMatrix, secondMatrix, threads);
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int firstColumns = columns(firstMatrix);
        int secondColumns = columns(secondMatrix);
        if (firstColumns != secondMatrix.length) {
            throw new IllegalArgumentException("First matrix columns must match second matrix rows.");
        }
        if (threads < 1) {
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int workers = Math.min(threads, rows);
        double[][] result = new double[rows][secondColumns];

        var pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<?>> jobs = new ArrayList<>();
            // give each worker its own chunk of rows
            for (int i = 0; i < workers; i++) {
                int start = (int) ((long) i * rows / workers);
                int end = (int) ((long) (i + 1) * rows / workers);
                jobs.add(pool.submit(() -> multiplyRows(firstMatrix, secondMatrix, result, start, end)));
            }

            // wait for all the workers to finish
            for (Future<?> job : jobs) {
                job.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication interrupted.", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Matrix multiplication failed.", e.getCause());
        } finally {
            pool.shutdownNow();
        }
        return result;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result, int start, int end) {
        for (int i = start; i < end && !Thread.currentThread().isInterrupted(); i++) {
            double[] firstRow = first[i];
            double[] resultRow = result[i];
            // same loop order as in lab 1, go along the rows
            for (int k = 0; k < second.length; k++) {
                double value = firstRow[k];
                double[] secondRow = second[k];
                for (int j = 0; j < secondRow.length; j++) {
                    resultRow[j] += value * secondRow[j];
                }
            }
        }
    }

    private static int columns(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Matrix must not be empty.");
        }
        int width = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != width) {
                throw new IllegalArgumentException("Matrix rows must have the same length.");
            }
        }
        return width;
    }

    public static void main(String[] args) {
        int[] sizes = args.length == 0 ? new int[]{1000, 1600}
                : Arrays.stream(args).mapToInt(Integer::parseInt).toArray();
        int available = Runtime.getRuntime().availableProcessors();
        int runs = 7;
        Random random = new Random(42);

        for (int size : sizes) {
            if (size < 1) {
                throw new IllegalArgumentException("Matrix size must be positive.");
            }
        }

        System.out.printf("Available processors: %d. Median of %d runs.%n", available, runs);
        for (int size : sizes) {
            System.out.printf("%nMatrix size: %d x %d%n", size, size);
            int maxThreads = Math.min(available, size);
            // fill the matrices once so every run gets the same inputs
            double[][] first = randomMatrix(size, random);
            double[][] second = randomMatrix(size, random);
            double[][] expected = MatrixMult.multiplyOptimized(first, second);

            // warm up each version and check it against lab 1
            for (int threads = 0; threads <= maxThreads; threads++) {
                lastResult = multiplyForBenchmark(first, second, threads);
                if (!Arrays.deepEquals(expected, lastResult)) {
                    throw new IllegalStateException("Result differs from lab 1 with " + threads + " threads.");
                }
            }

            long[][] times = new long[maxThreads + 1][runs];
            for (int run = 0; run < runs; run++) {
                // vary which version runs first
                for (int offset = 0; offset <= maxThreads; offset++) {
                    int threads = (run + offset) % times.length;
                    long start = System.nanoTime();
                    double[][] result = multiplyForBenchmark(first, second, threads);
                    times[threads][run] = System.nanoTime() - start;
                    lastResult = result;
                }
            }

            for (long[] values : times) {
                Arrays.sort(values);
            }
            long baseline = times[0][runs / 2];
            int fastest = 1;
            System.out.printf(Locale.ROOT, "%-12s %10.3f ms%n", "Lab 1", baseline / 1e6);
            for (int threads = 1; threads <= maxThreads; threads++) {
                long median = times[threads][runs / 2];
                System.out.printf(Locale.ROOT, "%2d thread(s) %10.3f ms  %5.2fx%n",
                        threads, median / 1e6, (double) baseline / median);
                if (median < times[fastest][runs / 2]) {
                    fastest = threads;
                }
            }
            System.out.println("Best parallel median: " + fastest + " thread(s)");
        }
    }

    private static double[][] multiplyForBenchmark(double[][] first, double[][] second, int threads) {
        // use 0 for the original lab 1 method
        return threads == 0 ? MatrixMult.multiplyOptimized(first, second)
                : multiplyParallel(first, second, threads);
    }

    private static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int j = 0; j < row.length; j++) {
                row[j] = random.nextDouble();
            }
        }
        return matrix;
    }
}
