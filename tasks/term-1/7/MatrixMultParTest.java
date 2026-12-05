import java.util.Arrays;

public class MatrixMultParTest {
    public static void main(String[] args) {
        double[][] first = {
                {1, 2, 3}, {-1, 0, 2}, {0, 0, 0}, {3, 1, -2}, {2, -1, 4}
        };
        double[][] second = {{1, 2}, {3, 4}, {5, 6}};
        double[][] expected = {{22, 28}, {9, 10}, {0, 0}, {-4, -2}, {19, 24}};

        // 2 and 3 don't divide the rows  evenly, 8 is more than we need
        for (int threads : new int[]{1, 2, 3, 8}) {
            double[][] result = MatrixMultPar.multiplyParallel(first, second, threads);
            if (!Arrays.deepEquals(expected, result)) {
                throw new AssertionError("Wrong result with " + threads + " threads.");
            }
        }
        if (!Arrays.deepEquals(expected, MatrixMultPar.multiplyParallel(first, second))) {
            throw new AssertionError("Wrong result with the default thread count.");
        }

        expectInvalid(() -> MatrixMultPar.multiplyParallel(first, new double[][]{{1, 2}}, 2));
        expectInvalid(() -> MatrixMultPar.multiplyParallel(new double[][]{{1, 2}, {3}}, second, 2));
        expectInvalid(() -> MatrixMultPar.multiplyParallel(first, second, 0));
        System.out.println("Matrix multiplication checks passed.");
    }

    private static void expectInvalid(Runnable multiply) {
        try {
            multiply.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Invalid input was accepted.");
    }
}
