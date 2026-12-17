package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.BatchNormalization;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.nd4j.linalg.schedule.ExponentialSchedule;
import org.nd4j.linalg.schedule.ScheduleType;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

public class App {

    private static final int CANVAS_DIM = 28;
    private static final int BATCH = 64;
    private static final int NUM_EPOCHS = 5;
    private static final int RNG_SEED = 67;
    private static final String WEIGHTS_FILENAME = "digit_classifier.bin";

    public static void main(String[] args) {
        try {
            boolean forceRetrain = false;
            String imageLocation = null;

            for (String item : args) {
                if ("--retrain".equalsIgnoreCase(item)) {
                    forceRetrain = true;
                } else {
                    imageLocation = item;
                }
            }

            MultiLayerNetwork network = initializeNetwork(forceRetrain);

            DataSetIterator validationSet = new MnistDataSetIterator(BATCH, false, RNG_SEED);
            Evaluation metrics = network.evaluate(validationSet);
            double accPercent = metrics.accuracy() * 100.0;
            System.out.printf(Locale.ROOT, "Итоговая точность на тестовой выборке: %.2f%% (%.4f)%n", accPercent, metrics.accuracy());

            if (imageLocation == null || imageLocation.trim().isEmpty()) {
                imageLocation = promptForImagePath();
            }

            if (imageLocation.isEmpty()) {
                System.err.println("Путь к файлу не был передан.");
                return;
            }

            Path targetPath = Path.of(imageLocation);
            if (!Files.isRegularFile(targetPath)) {
                System.err.println("Указанный файл отсутствует: " + targetPath.toAbsolutePath());
                return;
            }

            INDArray inputTensor = convertImageToTensor(targetPath.toFile());
            classifyDigit(network, inputTensor);

        } catch (IOException ex) {
            System.err.println("Ошибка ввода-вывода при работе с моделью или изображением: " + ex.getMessage());
        }
    }

    private static String promptForImagePath() {
        System.out.print("Укажите путь к картинке с рукописной цифрой: ");
        Scanner scanner = new Scanner(System.in);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    private static MultiLayerNetwork initializeNetwork(boolean forceRetrain) throws IOException {
        File savedWeights = new File(WEIGHTS_FILENAME);
        if (savedWeights.exists() && !forceRetrain) {
            System.out.println("Восстановление весов из файла: " + savedWeights.getName());
            return ModelSerializer.restoreMultiLayerNetwork(savedWeights);
        }

        System.out.println("Инициализация обучения на базе MNIST...");
        DataSetIterator trainSet = new MnistDataSetIterator(BATCH, true, RNG_SEED);

        MultiLayerNetwork network = new MultiLayerNetwork(assembleArchitecture());
        network.init();
        network.setListeners(new ScoreIterationListener(250));
        network.fit(trainSet, NUM_EPOCHS);

        ModelSerializer.writeModel(network, savedWeights, true);
        System.out.println("Параметры сети сохранены: " + savedWeights.getAbsolutePath());
        return network;
    }

    private static MultiLayerConfiguration assembleArchitecture() {
        var schedule = new ExponentialSchedule(ScheduleType.EPOCH, 0.001, 0.85);

        return new NeuralNetConfiguration.Builder()
                .seed(RNG_SEED)
                .l2(0.00005)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(schedule))
                .list()
                .layer(conv3x3(1, 16))
                .layer(new BatchNormalization())
                .layer(maxPool2x2())
                .layer(conv3x3(16, 32))
                .layer(new BatchNormalization())
                .layer(maxPool2x2())
                .layer(new DenseLayer.Builder().nOut(128).dropOut(0.5).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD).nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(CANVAS_DIM, CANVAS_DIM, 1)).build();
    }

    private static ConvolutionLayer conv3x3(int channelsIn, int filtersOut) {
        return new ConvolutionLayer.Builder(3, 3).nIn(channelsIn).nOut(filtersOut).padding(1, 1).activation(Activation.RELU).build();
    }

    private static SubsamplingLayer maxPool2x2() {
        return new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                .kernelSize(2, 2)
                .stride(2, 2)
                .build();
    }

    private static void classifyDigit(MultiLayerNetwork network, INDArray tensor) {
        INDArray distribution = network.output(tensor, false);
        int predictedClass = distribution.argMax(1).getInt(0);
        double probability = distribution.getDouble(0, predictedClass) * 100.0;

        System.out.printf(Locale.ROOT, "Результат распознавания: %d (вероятность %.2f%%)%n", predictedClass, probability);
    }

    private static INDArray convertImageToTensor(File sourceFile) throws IOException {
        BufferedImage source = ImageIO.read(sourceFile);
        if (source == null) {
            throw new IOException("Не удалось декодировать файл как изображение: " + sourceFile.getName());
        }

        Color corner = new Color(source.getRGB(0, 0), true);
        int avgCorner = (corner.getRed() + corner.getGreen() + corner.getBlue()) / 3;
        Color padColor = (corner.getAlpha() < 128 || avgCorner > 127) ? Color.WHITE : Color.BLACK;

        int maxSide = Math.max(source.getWidth(), source.getHeight());
        double ratio = (double) CANVAS_DIM / maxSide;
        int scaledW = Math.max(1, (int) Math.round(source.getWidth() * ratio));
        int scaledH = Math.max(1, (int) Math.round(source.getHeight() * ratio));

        Image scaled = source.getScaledInstance(scaledW, scaledH, Image.SCALE_SMOOTH);
        BufferedImage canvas = new BufferedImage(CANVAS_DIM, CANVAS_DIM, BufferedImage.TYPE_INT_RGB);

        Graphics2D g = canvas.createGraphics();
        g.setColor(padColor);
        g.fillRect(0, 0, CANVAS_DIM, CANVAS_DIM);
        g.drawImage(scaled, (CANVAS_DIM - scaledW) / 2, (CANVAS_DIM - scaledH) / 2, null);
        g.dispose();

        float[] pixels = new float[CANVAS_DIM * CANVAS_DIM];
        for (int y = 0; y < CANVAS_DIM; y++) {
            for (int x = 0; x < CANVAS_DIM; x++) {
                Color pixel = new Color(canvas.getRGB(x, y));
                float brightness = (pixel.getRed() + pixel.getGreen() + pixel.getBlue()) / (3.0f * 255.0f);
                pixels[y * CANVAS_DIM + x] = brightness;
            }
        }

        if (padColor == Color.WHITE) {
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = 1.0f - pixels[i];
            }
        }

        return Nd4j.create(pixels, new int[]{1, CANVAS_DIM * CANVAS_DIM});
    }


}
