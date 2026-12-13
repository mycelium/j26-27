public class MatrixMultTest {
    private static void check(String name, double[][] expected, double[][] actual) {
        if (!MatrixMult.equalMatrices(expected, actual)) {
            throw new AssertionError(name);
        }
        System.out.println(name + ": OK");
    }

    public static void main(String[] args) {
        double[][] a = {{1, 2}, {3, 4}};
        double[][] b = {{5, 6}, {7, 8}};
        double[][] expected = {{19, 22}, {43, 50}};
        check("Однопоточное умножение", expected, MatrixMult.multiply(a, b));
        check("Параллельное умножение", expected, MatrixMult.multiplyParallel(a, b));
        check("Один поток", expected, MatrixMult.multiplyParallel(a, b, 1));
        check("Потоков больше, чем строк", expected, MatrixMult.multiplyParallel(a, b, 5));

        double[][] c = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
        double[][] d = {{1, 2}, {3, 4}, {5, 6}};
        double[][] rectangular = {{22, 28}, {49, 64}, {76, 100}};
        check("Прямоугольный результат и неравное распределение строк", rectangular,
              MatrixMult.multiplyParallel(c, d, 2));
        check("Дробные числа и одна строка", new double[][]{{3.5}},
              MatrixMult.multiplyParallel(new double[][]{{0.5, 1.5}},
                                          new double[][]{{1}, {2}}));
        try {
            MatrixMult.multiplyParallel(new double[][]{{1, 2}}, new double[][]{{3}});
            throw new AssertionError("Ожидалась ошибка размеров");
        } catch (IllegalArgumentException e) {
            System.out.println("Несовместимые размеры: OK");
        }
        try {
            MatrixMult.multiplyParallel(a, b, 0);
            throw new AssertionError("Ожидалась ошибка числа потоков");
        } catch (IllegalArgumentException e) {
            System.out.println("Некорректное число потоков: OK");
        }
        System.out.println("Все 8 тестов прошли");
    }
}
