public class MatrixMultPar {

    // Parallel version. The rows of the result are split into parts,
    // and every thread computes its own part.
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        int threads = Runtime.getRuntime().availableProcessors();
        return multiplyParallel(firstMatrix, secondMatrix, threads);
    }

    // The same, but with a given number of threads (to find the best number)
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        int n = firstMatrix.length;
        int m = secondMatrix.length;
        int p = secondMatrix[0].length;

        if (firstMatrix[0].length != m) {
            throw new IllegalArgumentException("Wrong matrix sizes");
        }
        if (threads < 1) {
            threads = 1;
        }
        if (threads > n) {
            threads = n; // no more threads than rows
        }

        double[][] result = new double[n][p];
        Thread[] workers = new Thread[threads];

        for (int t = 0; t < threads; t++) {
            // rows from start to end-1 for this thread
            int start = n * t / threads;
            int end = n * (t + 1) / threads;

            workers[t] = new Thread(() -> {
                // same i, k, j order as in lab 1
                for (int i = start; i < end; i++) {
                    for (int k = 0; k < m; k++) {
                        double a = firstMatrix[i][k];
                        for (int j = 0; j < p; j++) {
                            result[i][j] += a * secondMatrix[k][j];
                        }
                    }
                }
            });
            workers[t].start();
        }

        // wait until all threads finish
        for (Thread w : workers) {
            try {
                w.join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
        return result;
    }

    // Single-thread version from lab 1 (loops i, k, j)
    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        int n = firstMatrix.length;
        int m = secondMatrix.length;
        int p = secondMatrix[0].length;

        if (firstMatrix[0].length != m) {
            throw new IllegalArgumentException("Wrong matrix sizes");
        }

        double[][] result = new double[n][p];

        for (int i = 0; i < n; i++) {
            for (int k = 0; k < m; k++) {
                double a = firstMatrix[i][k];
                for (int j = 0; j < p; j++) {
                    result[i][j] += a * secondMatrix[k][j];
                }
            }
        }
        return result;
    }

    static double[][] randomMatrix(int size) {
        double[][] matrix = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = Math.random();
            }
        }
        return matrix;
    }

    // true if all numbers are almost the same
    static boolean same(double[][] a, double[][] b) {
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < a[0].length; j++) {
                if (Math.abs(a[i][j] - b[i][j]) > 1e-9) {
                    return false;
                }
            }
        }
        return true;
    }

    // best time of 3 runs, in ms
    static long time(double[][] a, double[][] b, int threads) {
        long best = Long.MAX_VALUE;
        for (int r = 0; r < 3; r++) {
            long start = System.currentTimeMillis();
            if (threads == 0) {
                multiply(a, b);
            } else {
                multiplyParallel(a, b, threads);
            }
            best = Math.min(best, System.currentTimeMillis() - start);
        }
        return best;
    }

    public static void main(String[] args) {
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("Cores (availableProcessors): " + cores);

        // 1. small test, the answer must be [[58, 64], [139, 154]]
        double[][] a = {{1, 2, 3}, {4, 5, 6}};
        double[][] b = {{7, 8}, {9, 10}, {11, 12}};
        System.out.println("small test: " + java.util.Arrays.deepToString(multiplyParallel(a, b)));

        // 2. big matrices: single thread (lab 1) vs parallel with all cores
        int[] sizes = {500, 1000, 1500, 2000};
        System.out.println();
        System.out.println("size       1 thread (lab 1)   " + cores + " threads   speed-up   same result");
        for (int size : sizes) {
            double[][] first = randomMatrix(size);
            double[][] second = randomMatrix(size);

            // warm-up, so the JIT compiler has already compiled the code
            multiply(first, second);
            multiplyParallel(first, second);

            boolean ok = same(multiply(first, second), multiplyParallel(first, second));
            long single = time(first, second, 0);
            long parallel = time(first, second, cores);
            System.out.printf("%-10s %10d ms %12d ms %9.2fx   %s%n",
                    size + "x" + size, single, parallel, (double) single / parallel, ok);
        }

        // 3. finding the best number of threads: one size, different numbers of threads
        int size = 1500;
        double[][] first = randomMatrix(size);
        double[][] second = randomMatrix(size);
        multiplyParallel(first, second); // warm-up

        System.out.println();
        System.out.println("Number of threads for " + size + "x" + size + ":");
        int bestThreads = 1;
        long bestTime = Long.MAX_VALUE;
        for (int threads = 1; threads <= 2 * cores; threads++) {
            long t = time(first, second, threads);
            System.out.printf("%3d threads: %6d ms%n", threads, t);
            if (t < bestTime) {
                bestTime = t;
                bestThreads = threads;
            }
        }
        System.out.println("Best: " + bestThreads + " threads (" + bestTime + " ms)");
    }
}
