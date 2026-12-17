import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class MatrixMultPar {

    /**Default block size for tiling (tuned for typical L1/L2 cache). */
    private static final int BLOCK_SIZE = 64;

    /**
     *Multiplies two matrices. Returns a new matrix of size
     *firstMatrix.length x secondMatrix[0].length.
     *
     *Preconditions:
     *- both matrices are non-null and rectangular
     *- firstMatrix[0].length == secondMatrix.length
     */
    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {
        if (firstMatrix == null || secondMatrix == null) {
            throw new IllegalArgumentException("Matrices must not be null");
        }
        int rowsA = firstMatrix.length;
        if (rowsA == 0) {
            return new double[0][0];
        }
        int colsA = firstMatrix[0].length;
        int rowsB = secondMatrix.length;
        if (rowsB == 0) {
            return new double[rowsA][0];
        }
        int colsB = secondMatrix[0].length;

        if (colsA != rowsB) {
            throw new IllegalArgumentException(
                    "Incompatible dimensions: " + colsA + " != " + rowsB);
        }

        //Choose strategy by size
        if (rowsA * colsB < 10_000) {
            //Small matrices - simple sequential version is enough
            return multiplySimple(firstMatrix, secondMatrix);
        }
        else{
            return multiplyBlocked(firstMatrix, secondMatrix);
        }
    }

    // -------------------------------------------------------------------------
    //1. Simple triple-loop multiplication
    // -------------------------------------------------------------------------
    public static double[][] multiplySimple(double[][] A, double[][] B) {
        int m = A.length;
        int n = B[0].length;
        int p = B.length;
        double[][] C = new double[m][n];

        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                double sum = 0.0;
                for (int k = 0; k < p; k++) {
                    sum += A[i][k] * B[k][j];
                }
                C[i][j] = sum;
            }
        }
        return C;
    }

    // -------------------------------------------------------------------------
    //2. Optimized: transpose B first -> sequential access, then blocked loops
    // -------------------------------------------------------------------------
    public static double[][] multiplyBlocked(double[][] A, double[][] B) {
        int m = A.length;
        int n = B[0].length;
        int p = B.length;
        double[][] C = new double[m][n];

        //Transpose B for better spatial locality (B is accessed by columns)
        double[][] Bt = transpose(B);

        for (int i0 = 0; i0 < m; i0 += BLOCK_SIZE) {
            int iMax = Math.min(i0 + BLOCK_SIZE, m);
            for (int j0 = 0; j0 < n; j0 += BLOCK_SIZE) {
                int jMax = Math.min(j0 + BLOCK_SIZE, n);
                for (int k0 = 0; k0 < p; k0 += BLOCK_SIZE) {
                    int kMax = Math.min(k0 + BLOCK_SIZE, p);

                    //Micro-kernel over the block
                    for (int i = i0; i < iMax; i++) {
                        double[] Ai = A[i];
                        double[] Ci = C[i];
                        for (int j = j0; j < jMax; j++) {
                            double sum = Ci[j];
                            double[] Btj = Bt[j];
                            for (int k = k0; k < kMax; k++) {
                                sum += Ai[k] * Btj[k];
                            }
                            Ci[j] = sum;
                        }
                    }
                }
            }
        }
        return C;
    }

    // -------------------------------------------------------------------------
    //3. Parallel: row-blocks of C are distributed between worker threads
    // -------------------------------------------------------------------------

    /** Parallel multiplication using all available logical processors. */
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix,
                Runtime.getRuntime().availableProcessors());
    }

    /**
     * Parallel multiplication with an explicit number of threads.
     *
     * Same algorithm as {@link #multiplyBlocked} (transposed B + tiling), but the
     * outer loop over row-blocks of C is split between threads. Every row-block
     * of C is written by exactly one thread, so no synchronization on data is
     * needed. Blocks are handed out dynamically through an AtomicInteger counter,
     * which balances the load even if some threads are slower than others.
     */
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix,
                                              int threads) {
        if (firstMatrix == null || secondMatrix == null) {
            throw new IllegalArgumentException("Matrices must not be null");
        }
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be >= 1");
        }
        final int m = firstMatrix.length;
        if (m == 0) {
            return new double[0][0];
        }
        final int p = firstMatrix[0].length;
        if (secondMatrix.length == 0) {
            return new double[m][0];
        }
        final int n = secondMatrix[0].length;
        if (p != secondMatrix.length) {
            throw new IllegalArgumentException(
                    "Incompatible dimensions: " + p + " != " + secondMatrix.length);
        }

        final double[][] A = firstMatrix;
        final double[][] C = new double[m][n];
        final double[][] Bt = transpose(secondMatrix);

        final int blockRows = (m + BLOCK_SIZE - 1) / BLOCK_SIZE;
        final int workers = Math.min(threads, blockRows);

        if (workers <= 1) {
            computeRowBlocks(A, Bt, C, new AtomicInteger(0), blockRows, m, n, p);
            return C;
        }

        final AtomicInteger nextBlock = new AtomicInteger(0);
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            java.util.List<java.util.concurrent.Future<?>> futures = new java.util.ArrayList<>();
            for (int t = 0; t < workers; t++) {
                futures.add(pool.submit(() -> computeRowBlocks(A, Bt, C, nextBlock, blockRows, m, n, p)));
            }
            for (java.util.concurrent.Future<?> f : futures) {
                f.get(); // wait + propagate exceptions
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted", e);
        } catch (java.util.concurrent.ExecutionException e) {
            throw new RuntimeException(e.getCause());
        } finally {
            pool.shutdown();
            try {
                pool.awaitTermination(1, TimeUnit.MINUTES);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return C;
    }

    /** Worker body: repeatedly takes the next free row-block of C and computes it. */
    private static void computeRowBlocks(double[][] A, double[][] Bt, double[][] C,
                                         AtomicInteger nextBlock, int blockRows,
                                         int m, int n, int p) {
        int b;
        while ((b = nextBlock.getAndIncrement()) < blockRows) {
            int i0 = b * BLOCK_SIZE;
            int iMax = Math.min(i0 + BLOCK_SIZE, m);
            for (int j0 = 0; j0 < n; j0 += BLOCK_SIZE) {
                int jMax = Math.min(j0 + BLOCK_SIZE, n);
                for (int k0 = 0; k0 < p; k0 += BLOCK_SIZE) {
                    int kMax = Math.min(k0 + BLOCK_SIZE, p);
                    for (int i = i0; i < iMax; i++) {
                        double[] Ai = A[i];
                        double[] Ci = C[i];
                        for (int j = j0; j < jMax; j++) {
                            double sum = Ci[j];
                            double[] Btj = Bt[j];
                            for (int k = k0; k < kMax; k++) {
                                sum += Ai[k] * Btj[k];
                            }
                            Ci[j] = sum;
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    //Helpers
    // -------------------------------------------------------------------------
    private static double[][] transpose(double[][] M) {
        int rows = M.length;
        int cols = M[0].length;
        double[][] T = new double[cols][rows];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                T[j][i] = M[i][j];
            }
        }
        return T;
    }

    // -------------------------------------------------------------------------
    //Benchmark & demo
    // -------------------------------------------------------------------------
    public static void main(String[] args) {
        //Warm-up JVM
        System.out.println("Warming up JVM...");
        double[][] warmA = randomMatrix(200, 200);
        double[][] warmB = randomMatrix(200, 200);
        for (int i = 0; i < 5; i++) {
            multiply(warmA, warmB);
        }

        int[] sizes = {256, 512, 1024, 1536};

        System.out.println();
        System.out.printf("%-8s | %-14s | %-14s | %-10s%n",
                "Size", "Simple (ms)", "Blocked (ms)", "Speedup");
        System.out.println("---------+----------------+----------------+----------------");

        for (int n : sizes) {
            double[][] A = randomMatrix(n, n);
            double[][] B = randomMatrix(n, n);

            // Simple
            long t0 = System.nanoTime();
            double[][] C1 = multiplySimple(A, B);
            long t1 = System.nanoTime();
            double simpleMs = (t1 - t0) / 1_000_000.0;

            // Blocked
            t0 = System.nanoTime();
            double[][] C2 = multiplyBlocked(A, B);
            t1 = System.nanoTime();
            double blockedMs = (t1 - t0) / 1_000_000.0;


            //Sanity check (only for smaller sizes to keep runtime reasonable)
            if (n <= 512) {
                checkEqual(C1, C2, 1e-9);
            }
            System.out.printf("%-8d | %-14.2f | %-14.2f | %.2fx%n", 
                    n, simpleMs, blockedMs, simpleMs / blockedMs);

        }

        System.out.println();
        System.out.println("Notes:");
        System.out.println("  - Simple   : classic i-j-k triple loop");
        System.out.println("  - Blocked  : B transposed + loop tiling (block=" + BLOCK_SIZE + ")");
    }

    private static double[][] randomMatrix(int rows, int cols) {
        double[][] M = new double[rows][cols];
        java.util.Random rnd = new java.util.Random(42);
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                M[i][j] = rnd.nextDouble();
            }
        }
        return M;
    }

    private static void checkEqual(double[][] X, double[][] Y, double eps) {
        if (X.length != Y.length || X[0].length != Y[0].length) {
            throw new AssertionError("Dimension mismatch");
        }
        for (int i = 0; i < X.length; i++) {
            for (int j = 0; j < X[0].length; j++) {
                if (Math.abs(X[i][j] - Y[i][j]) > eps) {
                    throw new AssertionError(
                            String.format("Mismatch at [%d][%d]: %f vs %f",
                                    i, j, X[i][j], Y[i][j]));
                }
            }
        }
    }
}
