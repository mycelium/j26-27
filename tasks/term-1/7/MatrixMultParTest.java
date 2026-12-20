import java.util.Arrays;

public class MatrixMultParTest {

    public static void main(String[] args) {

        testSquareMatrices();
        testRectangularMatrices();
        testDifferentThreadCounts();
        testInvalidDimensions();
        testInvalidThreadCount();
        testEmptyMatrix();
        testDefaultMethod();

        System.out.println("All 7 tests passed!");
    }

    private static void testSquareMatrices() {

        double[][] a = {
                {1, 2},
                {3, 4}
        };

        double[][] b = {
                {5, 6},
                {7, 8}
        };

        double[][] expected = {
                {19, 22},
                {43, 50}
        };

        check(expected,
                MatrixMultPar.multiplyParallel(a, b, 2));
    }

    private static void testRectangularMatrices() {

        double[][] a = {
                {1, 2, 3},
                {4, 5, 6}
        };

        double[][] b = {
                {7, 8},
                {9, 10},
                {11, 12}
        };

        double[][] expected = {
                {58, 64},
                {139, 154}
        };

        check(expected,
                MatrixMultPar.multiplyParallel(a, b, 2));
    }

    private static void testDifferentThreadCounts() {

        double[][] a = {
                {1, 2},
                {3, 4},
                {5, 6},
                {7, 8},
                {9, 10}
        };

        double[][] b = {
                {2, 3},
                {4, 5}
        };

        double[][] expected =
                MatrixMult.multiplyOptimized(a, b);

        for (int threads = 1; threads <= 8; threads++) {
            check(expected,
                    MatrixMultPar.multiplyParallel(
                            a, b, threads
                    ));
        }
    }

    private static void testInvalidDimensions() {

        expectException(() ->
                MatrixMultPar.multiplyParallel(
                        new double[][]{{1, 2}},
                        new double[][]{{3, 4}},
                        2
                )
        );
    }

    private static void testInvalidThreadCount() {

        expectException(() ->
                MatrixMultPar.multiplyParallel(
                        new double[][]{{1}},
                        new double[][]{{2}},
                        0
                )
        );
    }

    private static void testEmptyMatrix() {

        expectException(() ->
                MatrixMultPar.multiplyParallel(
                        new double[0][0],
                        new double[][]{{1}},
                        2
                )
        );
    }

    private static void testDefaultMethod() {

        check(
                new double[][]{{6}},
                MatrixMultPar.multiplyParallel(
                        new double[][]{{2}},
                        new double[][]{{3}}
                )
        );
    }

    private static void check(
            double[][] expected, double[][] actual) {

        if (!Arrays.deepEquals(expected, actual)) {
            throw new AssertionError(
                    "Matrices are not equal"
            );
        }
    }

    private static void expectException(Runnable action) {

        try {
            action.run();
        } catch (IllegalArgumentException e) {
            return;
        }

        throw new AssertionError(
                "Expected IllegalArgumentException"
        );
    }
}