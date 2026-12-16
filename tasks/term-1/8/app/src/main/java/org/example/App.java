package org.example;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;
import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.PoolingType;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

/**
 * Распознавание рукописных цифр свёрточной сетью (DL4J, датасет MNIST).
 *
 * Команды:
 *   (без аргументов) | demo   обучить сеть при необходимости, измерить точность, проверить на изображениях
 *   train [эпох]              обучить сеть заново и сохранить (по умолчанию 3 эпохи)
 *   predict <файл>            распознать цифру на изображении (PNG, JPG, BMP, GIF)
 */
public class App {

    static final File MODEL_FILE = new File("model/mnist-cnn.zip");
    static final File SAMPLES_DIR = new File("samples");
    static final int DEFAULT_EPOCHS = 3;
    static final int SAMPLES_PER_DIGIT = 2;

    // оставлен из шаблона, его вызывает AppTest
    public String getGreeting() {
        return "Hello World!";
    }

    public static void main(String[] args) throws IOException {
        String command = args.length > 0 ? args[0] : "demo";
        switch (command) {
            case "train" -> {
                int epochs = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_EPOCHS;
                DigitClassifier classifier = trainAndSave(epochs);
                printAccuracy(classifier);
            }
            case "predict" -> {
                if (args.length < 2) {
                    printUsage();
                    return;
                }
                predictImage(new File(args[1]));
            }
            case "demo" -> {
                DigitClassifier classifier = MODEL_FILE.exists()
                        ? DigitClassifier.load(MODEL_FILE)
                        : trainAndSave(DEFAULT_EPOCHS);
                printAccuracy(classifier);
                runImageDemo(classifier);
            }
            default -> printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("Использование:");
        System.out.println("  ./gradlew run                                   обучение (если нужно), точность, проверка на изображениях");
        System.out.println("  ./gradlew run --args=\"train 5\"                  обучить заново (5 эпох) и сохранить модель");
        System.out.println("  ./gradlew run --args=\"predict /путь/цифра.png\"  распознать цифру на изображении");
    }

    private static DigitClassifier trainAndSave(int epochs) throws IOException {
        DigitClassifier classifier = DigitClassifier.train(epochs);
        classifier.save(MODEL_FILE);
        System.out.println("Модель сохранена: " + MODEL_FILE.getAbsolutePath());
        return classifier;
    }

    /** Точность на всех 10 000 тестовых изображениях MNIST. */
    private static void printAccuracy(DigitClassifier classifier) throws IOException {
        Evaluation evaluation = classifier.evaluateOnTestSet();
        System.out.println();
        System.out.printf("Точность модели на тестовой выборке MNIST (10000 изображений): %.2f%%%n",
                evaluation.accuracy() * 100);
        System.out.println(evaluation.stats());
    }

    // ---------------- распознавание цифры на изображении ----------------

    private static void predictImage(File file) throws IOException {
        if (!MODEL_FILE.exists()) {
            System.out.println("Модель не найдена (" + MODEL_FILE + "). Сначала выполните обучение: ./gradlew run");
            return;
        }
        float[] pixels;
        try {
            pixels = ImagePreprocessor.load(file);
        } catch (IllegalArgumentException | IOException e) {
            System.out.println("Ошибка: " + e.getMessage());
            return;
        }
        DigitClassifier.Prediction prediction = DigitClassifier.load(MODEL_FILE).predict(pixels);
        System.out.printf("Цифра на изображении: %d (уверенность %.1f%%)%n",
                prediction.digit(), prediction.confidence() * 100);
    }

    // ---------------- проверка на настоящих файлах-изображениях ----------------

    /** Изображение из тестовой выборки MNIST. */
    private record Sample(int digit, int index, float[] pixels) {
    }

    /**
     * Берёт по нескольку изображений каждой цифры из тестовой выборки, сохраняет их как PNG-файлы
     * в двух видах и распознаёт цифру, прочитав файл с диска, как это делал бы пользователь:
     *   digit_D_K.png      28x28, светлая цифра на чёрном (формат MNIST)
     *   digit_D_K_big.png  280x280, чёрная цифра на белом (как рисунок из Paint)
     */
    private static void runImageDemo(DigitClassifier classifier) throws IOException {
        SAMPLES_DIR.mkdirs();
        List<Sample> samples = collectSamples(SAMPLES_PER_DIGIT);

        System.out.println();
        System.out.println("Проверка на изображениях (файлы в папке " + SAMPLES_DIR.getAbsolutePath() + "):");
        System.out.println("файл                 | цифра | 28x28, светлая на тёмном | 280x280, чёрная на белом");

        int correctSmall = 0;
        int correctBig = 0;
        for (Sample sample : samples) {
            String name = "digit_" + sample.digit() + "_" + sample.index();
            File small = new File(SAMPLES_DIR, name + ".png");
            File big = new File(SAMPLES_DIR, name + "_big.png");
            writePng(ImagePreprocessor.toImage(sample.pixels(), 1, false), small);
            writePng(ImagePreprocessor.toImage(sample.pixels(), 10, true), big);

            DigitClassifier.Prediction fromSmall = classifier.predict(ImagePreprocessor.load(small));
            DigitClassifier.Prediction fromBig = classifier.predict(ImagePreprocessor.load(big));
            if (fromSmall.digit() == sample.digit()) {
                correctSmall++;
            }
            if (fromBig.digit() == sample.digit()) {
                correctBig++;
            }
            System.out.printf("%-20s | %5d | %-24s | %s%n", name + ".png", sample.digit(),
                    describe(fromSmall), describe(fromBig));
        }
        System.out.printf("Распознано верно: %d из %d (28x28), %d из %d (280x280)%n",
                correctSmall, samples.size(), correctBig, samples.size());
    }

    private static String describe(DigitClassifier.Prediction prediction) {
        return String.format("%d (%.1f%%)", prediction.digit(), prediction.confidence() * 100);
    }

    private static void writePng(BufferedImage image, File file) throws IOException {
        ImageIO.write(image, "png", file);
    }

    private static List<Sample> collectSamples(int perDigit) throws IOException {
        int[] counts = new int[DigitClassifier.CLASSES];
        List<Sample> samples = new ArrayList<>();
        DataSetIterator testData = new MnistDataSetIterator(100, false, 12345);
        while (testData.hasNext() && samples.size() < perDigit * DigitClassifier.CLASSES) {
            DataSet batch = testData.next();
            INDArray features = batch.getFeatures();
            INDArray labels = batch.getLabels();
            int rows = (int) features.size(0);
            for (int i = 0; i < rows; i++) {
                int digit = DigitClassifier.argMax(labels.getRow(i).toFloatVector());
                if (counts[digit] < perDigit) {
                    counts[digit]++;
                    samples.add(new Sample(digit, counts[digit], features.getRow(i).toFloatVector()));
                }
            }
        }
        samples.sort(Comparator.comparingInt(Sample::digit).thenComparingInt(Sample::index));
        return samples;
    }

    // =====================================================================
    //  ПОДГОТОВКА ИЗОБРАЖЕНИЯ
    // =====================================================================

    /**
     * Превращает произвольное изображение с цифрой в вектор формата MNIST:
     * 28x28 пикселей, светлая цифра на тёмном фоне, значения от 0 до 1.
     *
     * Шаги (так устроены сами картинки MNIST):
     * 1. цвет приводится к яркости, прозрачность считается белым фоном;
     * 2. определяется, что фон, а что "чернила": фон берётся по краям картинки,
     *    если он светлый, изображение инвертируется;
     * 3. цифра обрезается по границам и масштабируется так, чтобы большая сторона
     *    стала 20 пикселей (с сохранением пропорций);
     * 4. цифра помещается в поле 28x28 так, чтобы её центр масс оказался в центре.
     *
     * Класс не зависит от DL4J, поэтому его можно тестировать отдельно.
     */
    static final class ImagePreprocessor {

        static final int SIZE = 28;
        private static final int DIGIT_BOX = 20;
        private static final float INK_THRESHOLD = 0.25f;   // с какой яркости пиксель считается цифрой
        private static final float MIN_CONTRAST = 0.1f;     // меньший контраст значит, что цифры нет

        private ImagePreprocessor() {
        }

        /** Читает файл изображения (PNG, JPG, BMP, GIF) и готовит вектор из 784 чисел. */
        static float[] load(File file) throws IOException {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                throw new IOException("Не удалось прочитать изображение (неподдерживаемый формат?): " + file);
            }
            return preprocess(image);
        }

        /**
         * Готовит вектор из 784 чисел (строка за строкой).
         *
         * @throws IllegalArgumentException если на изображении нет контраста (пустая картинка)
         */
        static float[] preprocess(BufferedImage image) {
            int width = image.getWidth();
            int height = image.getHeight();
            float[][] brightness = toBrightness(image);

            // 1-2. Полярность: фон определяем по краям картинки.
            float border = borderAverage(brightness);
            boolean darkInk = border > 0.5f;
            float background = darkInk ? 1f - border : border;

            float[][] ink = new float[height][width];
            float max = 0f;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float v = darkInk ? 1f - brightness[y][x] : brightness[y][x];
                    v = Math.max(0f, v - background);
                    ink[y][x] = v;
                    max = Math.max(max, v);
                }
            }
            if (max < MIN_CONTRAST) {
                throw new IllegalArgumentException("На изображении не найдена цифра: нет контраста между цифрой и фоном");
            }
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    ink[y][x] /= max;
                }
            }

            // 3. Рамка вокруг цифры и масштабирование до 20 пикселей по большей стороне.
            int minX = width;
            int maxX = -1;
            int minY = height;
            int maxY = -1;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (ink[y][x] >= INK_THRESHOLD) {
                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            int cropW = maxX - minX + 1;
            int cropH = maxY - minY + 1;
            float[][] cropped = new float[cropH][cropW];
            for (int y = 0; y < cropH; y++) {
                System.arraycopy(ink[minY + y], minX, cropped[y], 0, cropW);
            }

            double scale = (double) DIGIT_BOX / Math.max(cropW, cropH);
            int newW = Math.max(1, (int) Math.round(cropW * scale));
            int newH = Math.max(1, (int) Math.round(cropH * scale));
            float[][] resized = resize(cropped, newW, newH);

            // 4. Центр масс цифры помещаем в центр поля 28x28.
            double mass = 0;
            double cx = 0;
            double cy = 0;
            for (int y = 0; y < newH; y++) {
                for (int x = 0; x < newW; x++) {
                    mass += resized[y][x];
                    cx += resized[y][x] * (x + 0.5);
                    cy += resized[y][x] * (y + 0.5);
                }
            }
            cx /= mass;
            cy /= mass;
            int offsetX = clamp((int) Math.round(SIZE / 2.0 - cx), 0, SIZE - newW);
            int offsetY = clamp((int) Math.round(SIZE / 2.0 - cy), 0, SIZE - newH);

            float[] result = new float[SIZE * SIZE];
            for (int y = 0; y < newH; y++) {
                for (int x = 0; x < newW; x++) {
                    result[(offsetY + y) * SIZE + (offsetX + x)] = Math.min(1f, Math.max(0f, resized[y][x]));
                }
            }
            return result;
        }

        /**
         * Превращает вектор 28x28 обратно в изображение (серые тона в RGB).
         *
         * @param scale      во сколько раз увеличить каждый пиксель
         * @param darkOnLight true: тёмная цифра на светлом фоне (как нарисовано в Paint),
         *                    false: светлая на тёмном (как в MNIST)
         */
        static BufferedImage toImage(float[] pixels, int scale, boolean darkOnLight) {
            int size = SIZE * scale;
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float v = pixels[(y / scale) * SIZE + (x / scale)];
                    if (darkOnLight) {
                        v = 1f - v;
                    }
                    int gray = Math.round(Math.min(1f, Math.max(0f, v)) * 255f);
                    image.setRGB(x, y, (gray << 16) | (gray << 8) | gray);
                }
            }
            return image;
        }

        // ---------------- вспомогательные методы ----------------

        /** Яркость каждого пикселя от 0 (чёрный) до 1 (белый); прозрачное считается белым. */
        private static float[][] toBrightness(BufferedImage image) {
            int width = image.getWidth();
            int height = image.getHeight();
            float[][] result = new float[height][width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = image.getRGB(x, y);
                    float a = ((argb >>> 24) & 0xFF) / 255f;
                    float r = ((argb >> 16) & 0xFF) / 255f;
                    float g = ((argb >> 8) & 0xFF) / 255f;
                    float b = (argb & 0xFF) / 255f;
                    float luminance = 0.299f * r + 0.587f * g + 0.114f * b;
                    result[y][x] = luminance * a + (1f - a);
                }
            }
            return result;
        }

        /** Средняя яркость пикселей по периметру изображения. */
        private static float borderAverage(float[][] brightness) {
            int height = brightness.length;
            int width = brightness[0].length;
            double sum = 0;
            int count = 0;
            for (int x = 0; x < width; x++) {
                sum += brightness[0][x];
                count++;
                if (height > 1) {
                    sum += brightness[height - 1][x];
                    count++;
                }
            }
            for (int y = 1; y < height - 1; y++) {
                sum += brightness[y][0];
                count++;
                if (width > 1) {
                    sum += brightness[y][width - 1];
                    count++;
                }
            }
            return (float) (sum / count);
        }

        /** Масштабирование усреднением по площади (хорошо работает и для уменьшения, и для увеличения). */
        private static float[][] resize(float[][] src, int newW, int newH) {
            int srcH = src.length;
            int srcW = src[0].length;
            float[][] dst = new float[newH][newW];
            for (int ty = 0; ty < newH; ty++) {
                double y0 = (double) ty * srcH / newH;
                double y1 = (double) (ty + 1) * srcH / newH;
                for (int tx = 0; tx < newW; tx++) {
                    double x0 = (double) tx * srcW / newW;
                    double x1 = (double) (tx + 1) * srcW / newW;
                    double sum = 0;
                    double weightSum = 0;
                    for (int sy = (int) Math.floor(y0); sy < Math.min(srcH, (int) Math.ceil(y1)); sy++) {
                        double wy = Math.min(sy + 1, y1) - Math.max(sy, y0);
                        for (int sx = (int) Math.floor(x0); sx < Math.min(srcW, (int) Math.ceil(x1)); sx++) {
                            double wx = Math.min(sx + 1, x1) - Math.max(sx, x0);
                            sum += src[sy][sx] * wy * wx;
                            weightSum += wy * wx;
                        }
                    }
                    dst[ty][tx] = (float) (sum / weightSum);
                }
            }
            return dst;
        }

        private static int clamp(int value, int low, int high) {
            return Math.max(low, Math.min(high, value));
        }
    }

    // =====================================================================
    //  СВЁРТОЧНАЯ НЕЙРОННАЯ СЕТЬ (DL4J)
    // =====================================================================

    /**
     * Свёрточная нейронная сеть (архитектура LeNet) для распознавания цифр MNIST.
     *
     * Вход: вектор из 784 чисел (изображение 28x28, значения 0..1, светлая цифра на тёмном фоне).
     * Выход: 10 вероятностей, по одной на цифру 0..9.
     */
    static final class DigitClassifier {

        static final int CLASSES = 10;
        private static final int BATCH_SIZE = 64;
        private static final int SEED = 123;
        private static final int DATA_SEED = 12345;

        private final MultiLayerNetwork model;

        private DigitClassifier(MultiLayerNetwork model) {
            this.model = model;
        }

        /** Результат распознавания: цифра и вероятности всех десяти классов. */
        record Prediction(int digit, float[] probabilities) {
            float confidence() {
                return probabilities[digit];
            }
        }

        // ---------------- создание и обучение ----------------

        private static MultiLayerConfiguration buildConfiguration() {
            return new NeuralNetConfiguration.Builder()
                    .seed(SEED)
                    .l2(0.0005)
                    .weightInit(WeightInit.XAVIER)
                    .updater(new Adam(1e-3))
                    .list()
                    // свёртка 5x5, 20 фильтров
                    .layer(new ConvolutionLayer.Builder(5, 5)
                            .nIn(1)
                            .stride(1, 1)
                            .nOut(20)
                            .activation(Activation.IDENTITY)
                            .build())
                    // уменьшение в 2 раза (максимум по окну 2x2)
                    .layer(new SubsamplingLayer.Builder(PoolingType.MAX)
                            .kernelSize(2, 2)
                            .stride(2, 2)
                            .build())
                    // свёртка 5x5, 50 фильтров
                    .layer(new ConvolutionLayer.Builder(5, 5)
                            .stride(1, 1)
                            .nOut(50)
                            .activation(Activation.IDENTITY)
                            .build())
                    .layer(new SubsamplingLayer.Builder(PoolingType.MAX)
                            .kernelSize(2, 2)
                            .stride(2, 2)
                            .build())
                    // полносвязный слой
                    .layer(new DenseLayer.Builder()
                            .activation(Activation.RELU)
                            .nOut(500)
                            .build())
                    // выход: 10 классов, вероятности через softmax
                    .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                            .nOut(CLASSES)
                            .activation(Activation.SOFTMAX)
                            .build())
                    // вход: плоский вектор 784 = изображение 28x28 с одним каналом
                    .setInputType(InputType.convolutionalFlat(28, 28, 1))
                    .build();
        }

        /**
         * Обучает новую сеть на обучающей выборке MNIST (60 000 изображений).
         * После каждой эпохи печатает точность на тестовой выборке (10 000 изображений).
         * При первом запуске MNIST скачивается из интернета и кэшируется на диске.
         */
        static DigitClassifier train(int epochs) throws IOException {
            System.out.println("Загрузка MNIST (при первом запуске датасет скачивается)...");
            DataSetIterator trainData = new MnistDataSetIterator(BATCH_SIZE, true, DATA_SEED);
            DataSetIterator testData = new MnistDataSetIterator(BATCH_SIZE, false, DATA_SEED);

            MultiLayerNetwork network = new MultiLayerNetwork(buildConfiguration());
            network.init();
            DigitClassifier classifier = new DigitClassifier(network);

            for (int epoch = 1; epoch <= epochs; epoch++) {
                long start = System.nanoTime();
                network.fit(trainData);   // одна эпоха: проход по всем обучающим изображениям
                double seconds = (System.nanoTime() - start) / 1_000_000_000.0;
                Evaluation evaluation = network.evaluate(testData);
                System.out.printf("Эпоха %d из %d: точность на тесте %.2f%% (%.0f с)%n",
                        epoch, epochs, evaluation.accuracy() * 100, seconds);
            }
            return classifier;
        }

        // ---------------- сохранение и загрузка ----------------

        void save(File file) throws IOException {
            File parent = file.getAbsoluteFile().getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            model.save(file, true);
        }

        static DigitClassifier load(File file) throws IOException {
            return new DigitClassifier(MultiLayerNetwork.load(file, true));
        }

        // ---------------- точность ----------------

        /** Оценка модели на всех 10 000 тестовых изображениях MNIST. */
        Evaluation evaluateOnTestSet() throws IOException {
            DataSetIterator testData = new MnistDataSetIterator(BATCH_SIZE, false, DATA_SEED);
            return model.evaluate(testData);
        }

        // ---------------- распознавание ----------------

        /** Распознаёт цифру по вектору из 784 чисел (см. ImagePreprocessor). */
        Prediction predict(float[] pixels) {
            if (pixels.length != ImagePreprocessor.SIZE * ImagePreprocessor.SIZE) {
                throw new IllegalArgumentException("Ожидается вектор из 784 чисел, получено " + pixels.length);
            }
            INDArray input = Nd4j.create(new float[][] {pixels});   // форма [1, 784]
            INDArray output = model.output(input);                   // форма [1, 10]
            float[] probabilities = output.toFloatVector();
            return new Prediction(argMax(probabilities), probabilities);
        }

        /** Индекс наибольшего элемента. */
        static int argMax(float[] values) {
            int best = 0;
            for (int i = 1; i < values.length; i++) {
                if (values[i] > values[best]) {
                    best = i;
                }
            }
            return best;
        }
    }
}
