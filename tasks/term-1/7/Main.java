import java.util.*;

public class Main {
    static final int ROUNDS = 5;
    static final List<Integer> THREAD_COUNTS = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 16, 24);
    static final int SINGLE = 0;  // MatrixMult3.multiply
    static final int API = -1;    // multiplyParallel(a, b) из задания

    public static void main(String[] args) {
        System.out.println("Логических ядер: " + Runtime.getRuntime().availableProcessors());
        warmUp();
        run(1000, 2000, 1000);
        run(2000, 4000, 2000);
    }

    static double[][] random(int rows, int cols, Random rnd) {
        double[][] m = new double[rows][cols];
        for (double[] row : m)
            for (int j = 0; j < cols; j++) row[j] = rnd.nextDouble();
        return m;
    }

    // прогрев JIT, чтобы первые замеры не были заниженными
    static void warmUp() {
        Random rnd = new Random(1);
        double[][] a = random(300, 300, rnd), b = random(300, 300, rnd);
        for (int i = 0; i < 10; i++) {
            MatrixMult3.multiply(a, b);
            MatrixMultPar.multiplyParallel(a, b);
        }
    }

    static double maxDiff(double[][] x, double[][] y) {
        double d = 0;
        for (int i = 0; i < x.length; i++)
            for (int j = 0; j < x[i].length; j++)
                d = Math.max(d, Math.abs(x[i][j] - y[i][j]));
        return d;
    }

    static double[][] multiply(int variant, double[][] a, double[][] b) {
        if (variant == SINGLE) return MatrixMult3.multiply(a, b);
        if (variant == API) return MatrixMultPar.multiplyParallel(a, b);
        return MatrixMultPar.multiplyParallel(a, b, variant);
    }

    static double median(long[] x) {
        long[] s = x.clone();
        Arrays.sort(s);
        return s[s.length / 2] / 1e9;
    }

    static double min(long[] x) {
        return Arrays.stream(x).min().getAsLong() / 1e9;
    }

    static void run(int n, int m, int p) {
        Random rnd = new Random(42);
        double[][] a = random(n, m, rnd), b = random(m, p, rnd);
        System.out.printf("%nМатрицы %dx%d и %dx%d%n", n, m, m, p);

        double[][] expected = MatrixMult3.multiply(a, b);

        List<Integer> variants = new ArrayList<>();
        variants.add(SINGLE);
        variants.add(API);
        variants.addAll(THREAD_COUNTS);

        Map<Integer, long[]> times = new HashMap<>();
        for (int v : variants) times.put(v, new long[ROUNDS]);

        Random shuffler = new Random(7);
        for (int round = 0; round < ROUNDS; round++) {
            Collections.shuffle(variants, shuffler);   // порядок меняется в каждом круге
            for (int v : variants) {
                long t0 = System.nanoTime();
                double[][] res = multiply(v, a, b);
                times.get(v)[round] = System.nanoTime() - t0;
                if (round == 0 && maxDiff(expected, res) > 1e-9)
                    throw new IllegalStateException("Неверный результат, вариант " + v);
            }
        }

        double single = median(times.get(SINGLE));
        System.out.printf("Один поток (MatrixMult3): мин %.2f с, медиана %.2f с%n",
                min(times.get(SINGLE)), single);
        for (int t : THREAD_COUNTS) {
            long[] x = times.get(t);
            System.out.printf("Потоков %2d: мин %.2f с, медиана %.2f с, ускорение %.2f%n",
                    t, min(x), median(x), single / median(x));
        }
        long[] x = times.get(API);
        System.out.printf("multiplyParallel(a, b): мин %.2f с, медиана %.2f с, ускорение %.2f%n",
                min(x), median(x), single / median(x));
    }
}