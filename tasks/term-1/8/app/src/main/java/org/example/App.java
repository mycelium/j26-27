package org.example;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.dataset.DataSet;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.preprocessor.CnnToFeedForwardPreProcessor;
import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.deeplearning4j.eval.Evaluation;

public class App {


    private static INDArray loadDigitImage(String path) throws Exception {
        BufferedImage original = ImageIO.read(new File(path));

        if (original == null) {
            throw new IllegalArgumentException(
                    "Не удалось загрузить изображение: " + path
            );
        }

        int width = original.getWidth();
        int height = original.getHeight();

        // Определяем цвет фона по углам изображения
        int corners = (
                (original.getRGB(0, 0) >> 16) & 255
        ) + (
                (original.getRGB(width - 1, 0) >> 16) & 255
        ) + (
                (original.getRGB(0, height - 1) >> 16) & 255
        ) + (
                (original.getRGB(width - 1, height - 1) >> 16) & 255
        );

        boolean whiteBackground = corners / 4 > 127;

        BufferedImage gray = new BufferedImage(
                width, height, BufferedImage.TYPE_BYTE_GRAY
        );

        int minX = width;
        int minY = height;
        int maxX = -1;
        int maxY = -1;

        // Преобразуем изображение и находим границы цифры
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = original.getRGB(x, y);

                int r = (rgb >> 16) & 255;
                int g = (rgb >> 8) & 255;
                int b = rgb & 255;

                int brightness = (r + g + b) / 3;

                int value = whiteBackground
                        ? 255 - brightness
                        : brightness;

                gray.getRaster().setSample(x, y, 0, value);

                if (value > 30) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            throw new IllegalArgumentException(
                    "На изображении не найдена цифра"
            );
        }

        int digitWidth = maxX - minX + 1;
        int digitHeight = maxY - minY + 1;

        // Сохраняем пропорции и помещаем цифру в область 20x20
        double scale = 20.0 / Math.max(digitWidth, digitHeight);

        int newWidth = Math.max(1, (int) Math.round(digitWidth * scale));
        int newHeight = Math.max(1, (int) Math.round(digitHeight * scale));

        BufferedImage result = new BufferedImage(
                28, 28, BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D graphics = result.createGraphics();

        graphics.setColor(java.awt.Color.BLACK);
        graphics.fillRect(0, 0, 28, 28);

        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        int offsetX = (28 - newWidth) / 2;
        int offsetY = (28 - newHeight) / 2;

        graphics.drawImage(
                gray,
                offsetX, offsetY,
                offsetX + newWidth, offsetY + newHeight,
                minX, minY,
                maxX + 1, maxY + 1,
                null
        );

        graphics.dispose();

        INDArray input = Nd4j.create(1, 1, 28, 28);

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                double value =
                        result.getRaster().getSample(x, y, 0) / 255.0;

                input.putScalar(new long[]{0, 0, y, x}, value);
            }
        }

        return input;
    }


    private static DataSet reshapeDataSet(DataSet dataSet) {
        INDArray features = dataSet.getFeatures();

        features = features.reshape(
                features.size(0),
                1,
                28,
                28
        );

        dataSet.setFeatures(features);

        return dataSet;
    }

    public static void main(String[] args) throws Exception {

        int batchSize = 64;
        int epochs = 3;
        int seed = 123;

        System.out.println("Загрузка MNIST...");

        DataSetIterator trainData =
                new MnistDataSetIterator(batchSize, true, seed);

        DataSetIterator testData =
                new MnistDataSetIterator(batchSize, false, seed);

        System.out.println("Создание нейронной сети...");

        MultiLayerConfiguration configuration =
                new NeuralNetConfiguration.Builder()
                        .seed(seed)
                        .updater(new Adam(0.001))
                        .list()
                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nIn(1)
                                .nOut(20)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())
                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nIn(20)
                                .nOut(50)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())
                        .layer(new DenseLayer.Builder()
                                .nIn(800)
                                .nOut(100)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new OutputLayer.Builder(
                                LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                                .nIn(100)
                                .nOut(10)
                                .activation(Activation.SOFTMAX)
                                .build())
                        .setInputType(InputType.convolutional(28, 28, 1))
                        .build();

        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();

        model.setListeners(new ScoreIterationListener(100));

        System.out.println("Начало обучения...");

        long startTime = System.currentTimeMillis();

        for (int epoch = 0; epoch < epochs; epoch++) {

            while (trainData.hasNext()) {
                DataSet batch = trainData.next();

                batch = reshapeDataSet(batch);

                model.fit(batch);
            }

            trainData.reset();

            System.out.println("Эпоха " + (epoch + 1)
                    + " из " + epochs + " завершена");
        }

        long trainingTime = System.currentTimeMillis() - startTime;

        System.out.println("Обучение завершено.");
        System.out.println("Время обучения: "
                + trainingTime / 1000.0 + " секунд");

        System.out.println("Проверка модели...");

        Evaluation evaluation = new Evaluation(10);

        while (testData.hasNext()) {
            DataSet batch = testData.next();

            batch = reshapeDataSet(batch);

            INDArray output = model.output(batch.getFeatures());

            evaluation.eval(batch.getLabels(), output);
        }

        testData.reset();

        System.out.println(evaluation.stats());
        System.out.println("Точность модели: "
                + evaluation.accuracy() * 100 + "%");

        if (args.length > 0) {
            System.out.println("\nРаспознавание собственного изображения:");

            INDArray image = loadDigitImage(args[0]);

            INDArray prediction = model.output(image);

            int predictedDigit = prediction.argMax(1).getInt(0);

            double probability = prediction.getDouble(0, predictedDigit);

            System.out.println("Распознанная цифра: " + predictedDigit);

            System.out.printf(
                    "Уверенность модели: %.2f%%%n",
                    probability * 100
            );
        }
    }
}