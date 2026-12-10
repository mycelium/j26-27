public final class MatrixMultParTest {
    private MatrixMultParTest() { }

    public static void main(String[] args) {
        double[][] first = {{1, 2, 3}, {4, 5, 6}};
        double[][] second = {{7, 8}, {9, 10}, {11, 12}};
        double[][] expected = {{58, 64}, {139, 154}};

        checkEquals(expected, MatrixMultPar.multiplySequential(first, second));
        checkEquals(expected, MatrixMultPar.multiplyParallel(first, second, 1));
        checkEquals(expected, MatrixMultPar.multiplyParallel(first, second, 4));

        expectIllegalArgument(() -> MatrixMultPar.multiplyParallel(first, new double[][] {{1}}, 2));
        expectIllegalArgument(() -> MatrixMultPar.multiplyParallel(first, second, 0));
        expectIllegalArgument(() -> MatrixMultPar.multiplySequential(new double[0][], second));
        System.out.println("Matrix multiplication checks passed.");
    }

    private static void checkEquals(double[][] expected, double[][] actual) {
        if (expected.length != actual.length) {
            throw new AssertionError("Unexpected row count.");
        }
        for (int i = 0; i < expected.length; i++) {
            if (!java.util.Arrays.equals(expected[i], actual[i])) {
                throw new AssertionError("Unexpected values in row " + i);
            }
        }
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected IllegalArgumentException.");
    }
}
