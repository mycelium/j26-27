import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

public class MatrixMultPar {
    private static final int RUNS = 5;
    private static final int MAX_POSITIONAL_THREAD_COUNT = 64;

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, Runtime.getRuntime().availableProcessors());
    }

    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int innerSize = columnCount(firstMatrix);
        int columns = columnCount(secondMatrix);
        if (innerSize != secondMatrix.length) {
            throw new IllegalArgumentException("Incompatible matrix dimensions.");
        }
        if (threads < 1) {
            throw new IllegalArgumentException("Thread count must be positive.");
        }

        int rows = firstMatrix.length;
        int workers = Math.min(threads, rows);
        double[][] result = new double[rows][columns];
        if (workers == 1) {
            multiplyRows(firstMatrix, secondMatrix, result, 0, rows);
            return result;
        }

        ExecutorService executor = Executors.newFixedThreadPool(workers);
        try {
            List<Callable<Void>> jobs = new ArrayList<>(workers);
            for (int worker = 0; worker < workers; worker++) {
                int from = (int) ((long) worker * rows / workers);
                int to = (int) ((long) (worker + 1) * rows / workers);
                jobs.add(() -> {
                    multiplyRows(firstMatrix, secondMatrix, result, from, to);
                    return null;
                });
            }
            for (Future<Void> job : executor.invokeAll(jobs)) {
                job.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Matrix multiplication was interrupted.", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("A matrix worker failed.", e.getCause());
        } finally {
            executor.shutdownNow();
        }
        return result;
    }

    private static int columnCount(double[][] matrix) {
        if (matrix == null || matrix.length == 0 || matrix[0] == null || matrix[0].length == 0) {
            throw new IllegalArgumentException("Matrices must have at least one row and one column.");
        }
        int columns = matrix[0].length;
        for (double[] row : matrix) {
            if (row == null || row.length != columns) {
                throw new IllegalArgumentException("Matrices must be rectangular.");
            }
        }
        return columns;
    }

    private static void multiplyRows(double[][] first, double[][] second, double[][] result, int from, int to) {
        for (int i = from; i < to; i++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("Matrix multiplication was interrupted.");
            }
            double[] firstRow = first[i];
            double[] resultRow = result[i];
            for (int k = 0; k < second.length; k++) {
                double value = firstRow[k];
                double[] secondRow = second[k];
                for (int j = 0; j < resultRow.length; j++) {
                    resultRow[j] += value * secondRow[j];
                }
            }
        }
    }

    public static void main(String[] args) {
        try {
            runBenchmarks(args);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println("Usage: MatrixMultPar [--sizes] [size ...] | --threads size count ...");
            System.exit(2);
        }
    }

    private static void runBenchmarks(String[] args) {
        int processors = Runtime.getRuntime().availableProcessors();
        boolean explicitSizes = args.length > 0 && args[0].equals("--sizes");
        boolean explicitThreads = args.length > 0 && args[0].equals("--threads");
        int[] numbers = Arrays.stream(args).skip(explicitSizes || explicitThreads ? 1 : 0)
                .mapToInt(MatrixMultPar::positiveInt).toArray();
        if (explicitThreads && numbers.length < 2) {
            throw new IllegalArgumentException("--threads requires a matrix size and at least one thread count.");
        }
        System.out.printf("JDK %s, %s, %d logical processors%n",
                Runtime.version(), System.getProperty("os.arch"), processors);
        // Различаем два позиционных формата. Флаги разрешают неоднозначные комбинации.
        boolean positionalThreads = !explicitSizes && numbers.length > 1
                && Arrays.stream(numbers, 1, numbers.length)
                         .allMatch(count -> count <= MAX_POSITIONAL_THREAD_COUNT && count < numbers[0]);
        if (explicitThreads || positionalThreads) {
            benchmark(numbers[0], Arrays.copyOfRange(numbers, 1, numbers.length));
            return;
        }

        int[] sizes = numbers.length == 0 ? new int[]{1000, 1500} : numbers;
        for (int size : sizes) {
            benchmark(size, IntStream.rangeClosed(1, Math.min(size, processors)).toArray());
        }
    }

    private static int positiveInt(String value) {
        int result = Integer.parseInt(value);
        if (result < 1) {
            throw new IllegalArgumentException("Matrix sizes and thread counts must be positive.");
        }
        return result;
    }

    private static void benchmark(int size, int[] threadCounts) {
        Random random = new Random(40101);
        double[][] first = randomMatrix(size, random);
        double[][] second = randomMatrix(size, random);
        System.out.printf("%n%d × %d, %d measurements per variant%n", size, size, RUNS);
        double[][] expected = MatrixMult.multiply(first, second);
        for (int threads : threadCounts) {
            verify(expected, multiplyParallel(first, second, threads));
        }

        int variants = threadCounts.length + 1;
        long[][] times = new long[variants][RUNS];
        for (int run = 0; run < RUNS; run++) {
            for (int position = 0; position < variants; position++) {
                int variant = (position + run) % variants;
                long start = System.nanoTime();
                double[][] actual = variant == 0 ? MatrixMult.multiply(first, second)
                        : multiplyParallel(first, second, threadCounts[variant - 1]);
                times[variant][run] = System.nanoTime() - start;
                verify(expected, actual);
            }
        }

        long sequential = median(times[0]);
        int bestThreads = threadCounts[0];
        long best = Long.MAX_VALUE;
        System.out.printf(Locale.ROOT, "Lab 1 (sequential): %.2f ms%n", sequential / 1e6);
        for (int i = 0; i < threadCounts.length; i++) {
            int threads = Math.min(size, threadCounts[i]);
            long elapsed = median(times[i + 1]);
            System.out.printf(Locale.ROOT, "%2d threads: %8.2f ms %6.2fx%n",
                    threads, elapsed / 1e6, (double) sequential / elapsed);
            if (elapsed < best) {
                best = elapsed;
                bestThreads = threads;
            }
        }
        System.out.printf("Best measured thread count: %d%n", bestThreads);
    }

    private static double[][] randomMatrix(int size, Random random) {
        double[][] matrix = new double[size][size];
        for (double[] row : matrix) {
            for (int column = 0; column < row.length; column++) {
                row[column] = random.nextDouble() - 0.5;
            }
        }
        return matrix;
    }

    private static void verify(double[][] expected, double[][] actual) {
        if (!Arrays.deepEquals(expected, actual)) {
            throw new IllegalStateException("The result differs from the sequential implementation.");
        }
    }

    private static long median(long[] times) {
        Arrays.sort(times);
        return times[times.length / 2];
    }
}
