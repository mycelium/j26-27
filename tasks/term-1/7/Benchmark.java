import java.util.Arrays;
import java.util.Random;
import java.util.Locale;
import java.util.function.Supplier;

public class Benchmark {

    private static final int REPEATS = 5;
    private static final int WARMUP = 2;

    private static volatile double[][] lastResult;

    public static void main(String[] args) {

        Locale.setDefault(Locale.US);

        int[] sizes = args.length == 0
                ? new int[]{500, 1000}
                : Arrays.stream(args)
                        .mapToInt(Integer::parseInt)
                        .toArray();

        int processors =
                Runtime.getRuntime().availableProcessors();

        int maxThreads = processors * 2;

        System.out.println(
                "Logical processors: " + processors
        );

        System.out.println("Warmup runs: " + WARMUP);
        System.out.println("Measured runs: " + REPEATS);

        for (int size : sizes) {

            if (size <= 0) {
                throw new IllegalArgumentException(
                        "Matrix size must be positive"
                );
            }

            runBenchmark(size, maxThreads);
        }
    }

    private static void runBenchmark(
            int size, int maxThreads) {

        System.out.printf(
                "%nMatrix size: %d x %d%n", size, size
        );

        Random random = new Random(42);

        double[][] a = randomMatrix(size, random);
        double[][] b = randomMatrix(size, random);

        double[][] expected =
                MatrixMult.multiplyOptimized(a, b);

        double naiveTime = measure(
                () -> MatrixMult.multiply(a, b),
                expected
        );

        double optimizedTime = measure(
                () -> MatrixMult.multiplyOptimized(a, b),
                expected
        );

        System.out.printf(
                "Lab 1 naive:     %.3f ms%n", naiveTime
        );

        System.out.printf(
                "Lab 1 optimized: %.3f ms%n", optimizedTime
        );

        System.out.printf(
                "%n%8s %14s %12s %12s%n",
                "Threads", "Time (ms)", "Speedup", "Efficiency"
        );

        double bestTime = Double.POSITIVE_INFINITY;
        int bestThreads = 1;

        for (int t = 1; t <= maxThreads; t++) {

            final int threads = t;

            double time = measure(
                    () -> MatrixMultPar.multiplyParallel(
                            a, b, threads
                    ),
                    expected
            );

            double speedup = optimizedTime / time;
            double efficiency = speedup / threads * 100;

            System.out.printf(
                    "%8d %14.3f %11.2fx %11.2f%%%n",
                    threads, time, speedup, efficiency
            );

            if (time < bestTime) {
                bestTime = time;
                bestThreads = threads;
            }
        }

        System.out.println(
                "\nBest thread count: " + bestThreads
        );

        System.out.printf(
                "Best time: %.3f ms%n", bestTime
        );

        System.out.printf(
                "Speedup vs naive: %.2fx%n",
                naiveTime / bestTime
        );

        System.out.printf(
                "Speedup vs optimized: %.2fx%n",
                optimizedTime / bestTime
        );

        System.out.println(
                "All results match: YES"
        );
    }

    private static double measure(
            Supplier<double[][]> operation,
            double[][] expected) {

        // JVM warmup
        for (int i = 0; i < WARMUP; i++) {
            lastResult = operation.get();
        }

        long[] times = new long[REPEATS];

        for (int i = 0; i < REPEATS; i++) {

            long start = System.nanoTime();

            double[][] result = operation.get();

            times[i] = System.nanoTime() - start;

            lastResult = result;

            if (!Arrays.deepEquals(expected, result)) {
                throw new IllegalStateException(
                        "Incorrect multiplication result"
                );
            }
        }

        Arrays.sort(times);

        return times[REPEATS / 2] / 1_000_000.0;
    }

    private static double[][] randomMatrix(
            int size, Random random) {

        double[][] matrix = new double[size][size];

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = random.nextDouble();
            }
        }

        return matrix;
    }
}