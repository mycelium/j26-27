import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class MatrixMultPar {

    // =====================================================================
    //  Однопоточная реализация из лабораторной 1 (без изменений)
    // =====================================================================

    public static double[][] multiply(double[][] firstMatrix, double[][] secondMatrix) {

        int rowsFirst = firstMatrix.length;
        int rowsSecond = secondMatrix.length;
        int colsFirst = firstMatrix[0].length;
        int colsSecond = secondMatrix[0].length;

        if (rowsSecond != colsFirst) {
            System.out.println("Ошибка: массивы не удовлетворяют условию для перемножения.");
            return null;
        }

        double[][] result = new double[rowsFirst][colsSecond];

        double[][] trans_secondMatrix = new double[colsSecond][rowsSecond];
        for (int i = 0; i < rowsSecond; i++) {
            for (int j = 0; j < colsSecond; j++) {
                trans_secondMatrix[j][i] = secondMatrix[i][j];
            }
        }

        for (int i = 0; i < rowsFirst; i++) {
            for (int j = 0; j < colsSecond; j++) {
                for (int k = 0; k < rowsSecond; k++) {
                    result[i][j] += firstMatrix[i][k] * trans_secondMatrix[j][k];
                }
            }
        }
        return result;
    }

    // =====================================================================
    //  Параллельная реализация
    // =====================================================================

    /** Число потоков по умолчанию: столько, сколько логических процессоров видит JVM. */
    static final int DEFAULT_THREADS = Runtime.getRuntime().availableProcessors();

    /**
     * Перемножает матрицы в нескольких потоках (число потоков по умолчанию).
     *
     * @throws IllegalArgumentException если размеры матриц не согласованы
     */
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix) {
        return multiplyParallel(firstMatrix, secondMatrix, DEFAULT_THREADS);
    }

    /**
     * Перемножает матрицы в заданном числе потоков.
     *
     * Строки результата делятся на непрерывные блоки примерно одинакового размера,
     * каждый блок считает свой поток. Потоки пишут в разные строки результата и
     * только читают исходные матрицы, поэтому блокировки не нужны.
     *
     * @param threads число потоков (не больше числа строк первой матрицы, лишние не создаются)
     * @throws IllegalArgumentException если размеры матриц не согласованы или threads < 1
     */
    public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix, int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("Число потоков должно быть не меньше 1: " + threads);
        }
        if (firstMatrix == null || secondMatrix == null
                || firstMatrix.length == 0 || secondMatrix.length == 0
                || firstMatrix[0].length == 0 || secondMatrix[0].length == 0) {
            throw new IllegalArgumentException("Матрицы не должны быть пустыми");
        }

        int rowsFirst = firstMatrix.length;
        int colsFirst = firstMatrix[0].length;
        int rowsSecond = secondMatrix.length;
        int colsSecond = secondMatrix[0].length;

        if (rowsSecond != colsFirst) {
            throw new IllegalArgumentException("Число столбцов первой матрицы (" + colsFirst
                    + ") не равно числу строк второй (" + rowsSecond + ")");
        }

        // Транспонируем вторую матрицу, как в лабораторной 1: так внутренний цикл
        // читает обе матрицы построчно (последовательно в памяти). Стоимость O(n^2)
        // пренебрежимо мала по сравнению с умножением O(n^3).
        double[][] transposed = new double[colsSecond][rowsSecond];
        for (int i = 0; i < rowsSecond; i++) {
            for (int j = 0; j < colsSecond; j++) {
                transposed[j][i] = secondMatrix[i][j];
            }
        }

        double[][] result = new double[rowsFirst][colsSecond];

        int tasks = Math.min(threads, rowsFirst);   // потоков больше, чем строк, не нужно
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        try {
            List<Future<?>> futures = new ArrayList<>(tasks);
            int base = rowsFirst / tasks;       // минимум строк на поток
            int extra = rowsFirst % tasks;      // первые extra потоков берут на строку больше
            int from = 0;
            for (int t = 0; t < tasks; t++) {
                int to = from + base + (t < extra ? 1 : 0);
                final int blockFrom = from;
                final int blockTo = to;
                futures.add(pool.submit(() ->
                        multiplyRows(firstMatrix, transposed, result, blockFrom, blockTo)));
                from = to;
            }
            for (Future<?> f : futures) {
                f.get();   // ждём завершения; заодно получаем исключения из потоков
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Умножение прервано", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("Ошибка в рабочем потоке", e.getCause());
        } finally {
            pool.shutdownNow();
        }
        return result;
    }

    /** Считает строки [from; to) результата. Порядок сложения тот же, что в multiply. */
    private static void multiplyRows(double[][] first, double[][] transposed,
                                     double[][] result, int from, int to) {
        int cols = transposed.length;
        int inner = transposed[0].length;
        for (int i = from; i < to; i++) {
            double[] rowFirst = first[i];
            double[] rowResult = result[i];
            for (int j = 0; j < cols; j++) {
                double[] colSecond = transposed[j];
                double sum = 0;
                for (int k = 0; k < inner; k++) {
                    sum += rowFirst[k] * colSecond[k];
                }
                rowResult[j] = sum;
            }
        }
    }

    // =====================================================================
    //  Генерация данных и замеры
    // =====================================================================

    static Random random = new Random(12345);   // фиксированный seed: одинаковые данные при каждом запуске

    public static double[][] generateMatrix(int rows, int cols) {
        double[][] m = new double[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                m[i][j] = random.nextInt(100) + 1;
            }
        }
        return m;
    }

    /** Время одного вызова в миллисекундах. */
    private static double timeMs(Runnable action) {
        long start = System.nanoTime();
        action.run();
        return (System.nanoTime() - start) / 1_000_000.0;
    }

    /** Медиана нескольких замеров (устойчива к единичным выбросам). */
    private static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /**
     * Запуск: java MatrixMult [размер] [повторов] [макс. потоков]
     *   размер        сторона квадратных матриц (по умолчанию 1500)
     *   повторов      сколько раз измерять каждый вариант, берётся медиана (по умолчанию 3)
     *   макс. потоков до скольки потоков перебирать (по умолчанию 2 * число процессоров)
     */
    public static void main(String[] args) {
        int size = args.length > 0 ? Integer.parseInt(args[0]) : 1500;
        int repeats = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        int cores = Runtime.getRuntime().availableProcessors();
        int maxThreads = args.length > 2 ? Integer.parseInt(args[2]) : 2 * cores;

        System.out.println("Платформа: " + System.getProperty("os.name") + " "
                + System.getProperty("os.arch") + ", доступно процессоров: " + cores
                + ", Java " + System.getProperty("java.version")
                + ", максимум памяти JVM: " + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " МБ");
        System.out.println("Размер матриц: " + size + "x" + size
                + ", повторов: " + repeats + " (берётся медиана)");

        double[][] a = generateMatrix(size, size);
        double[][] b = generateMatrix(size, size);

        // Прогрев JIT-компилятора на небольших матрицах: иначе первые замеры будут завышены.
        double[][] wa = generateMatrix(300, 300);
        double[][] wb = generateMatrix(300, 300);
        for (int i = 0; i < 5; i++) {
            multiply(wa, wb);
            multiplyParallel(wa, wb, cores);
        }

        // Однопоточная версия из лабораторной 1
        double[] seqTimes = new double[repeats];
        double[][] expected = null;
        for (int r = 0; r < repeats; r++) {
            final double[][][] holder = new double[1][][];
            seqTimes[r] = timeMs(() -> holder[0] = multiply(a, b));
            expected = holder[0];
        }
        double seq = median(seqTimes);
        System.out.println();
        System.out.println("Однопоточная multiply (лабораторная 1): " + fmt(seq) + " мс");

        // Параллельная версия при разном числе потоков
        System.out.println();
        System.out.println("| Потоков | Время, мс | Ускорение | Эффективность |");
        System.out.println("|---|---|---|---|");

        double[] medians = new double[maxThreads + 1];
        boolean correct = true;
        for (int t = 1; t <= maxThreads; t++) {
            final int threads = t;
            double[] times = new double[repeats];
            for (int r = 0; r < repeats; r++) {
                final double[][][] holder = new double[1][][];
                times[r] = timeMs(() -> holder[0] = multiplyParallel(a, b, threads));
                if (!Arrays.deepEquals(expected, holder[0])) {
                    correct = false;
                }
            }
            medians[t] = median(times);
            double speedup = seq / medians[t];
            System.out.println("| " + t + " | " + fmt(medians[t]) + " | "
                    + String.format(Locale.ROOT, "%.2f", speedup) + " | "
                    + String.format(Locale.ROOT, "%.0f%%", 100.0 * speedup / t) + " |");
        }

        // Оптимум: наименьшее число потоков, время которого не более чем на 5% хуже лучшего
        double best = Double.MAX_VALUE;
        int bestThreads = 1;
        for (int t = 1; t <= maxThreads; t++) {
            if (medians[t] < best) {
                best = medians[t];
                bestThreads = t;
            }
        }
        int recommended = bestThreads;
        for (int t = 1; t <= maxThreads; t++) {
            if (medians[t] <= best * 1.05) {
                recommended = t;
                break;
            }
        }

        System.out.println();
        System.out.println("Минимум времени: " + fmt(best) + " мс при " + bestThreads + " потоках");
        System.out.println("Рекомендуемое число потоков: " + recommended
                + " (наименьшее, при котором время не хуже минимума более чем на 5%)");
        System.out.println("Результаты параллельной и однопоточной версий "
                + (correct ? "совпадают" : "НЕ СОВПАДАЮТ"));
    }
}