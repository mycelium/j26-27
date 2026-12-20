package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.*;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class DigitClassifier {
    private static final int SIZE = 28;
    private static final int BATCH = 128;
    private static final int SEED = 42;
    private static final Path MODEL = Path.of("build", "mnist-model.zip");

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("train")) {
            train(3);
        } else if (args.length == 2 && args[0].equals("train")) {
            train(Integer.parseInt(args[1]));
        } else if (args.length == 2 && args[0].equals("predict")) {
            predict(Path.of(args[1]));
        } else {
            throw new IllegalArgumentException("Используйте train [эпохи] или predict <файл>");
        }
    }

    private static MultiLayerNetwork createModel() {
        var config = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).stride(2, 2)
                        .nOut(12).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(3, 3)
                        .nOut(16).activation(Activation.RELU).build())
                .layer(new DenseLayer.Builder().nOut(48).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MCXENT)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();
        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    private static void train(int epochs) throws IOException {
        if (epochs < 1) throw new IllegalArgumentException("Нужна хотя бы одна эпоха");
        MultiLayerNetwork model = createModel();
        var training = new MnistDataSetIterator(BATCH, true, SEED);
        long start = System.nanoTime();
        for (int i = 1; i <= epochs; i++) {
            model.fit(training);
            System.out.printf("Epoch %d/%d%n", i, epochs);
            training.reset();
        }
        training.close();
        System.out.printf(Locale.ROOT, "Training time: %.1f s%n", (System.nanoTime() - start) / 1e9);

        // Тестовые изображения не участвуют в обучении.
        var test = new MnistDataSetIterator(BATCH, false, SEED);
        var evaluation = model.evaluate(test);
        test.close();
        int total = evaluation.getNumRowCounter();
        System.out.printf(Locale.ROOT, "Test accuracy: %d/%d (%.2f%%)%n",
                Math.round(evaluation.accuracy() * total), total, evaluation.accuracy() * 100);
        Files.createDirectories(MODEL.getParent());
        model.save(MODEL.toFile(), false);
        System.out.println("Saved: " + MODEL);
    }

    private static INDArray readImage(Path path) throws IOException {
        BufferedImage input = ImageIO.read(path.toFile());
        if (input == null) throw new IOException("Не удалось прочитать изображение " + path);

        // Вписываем изображение в квадрат без растяжения.
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(input.getColorModel().hasAlpha() ? Color.WHITE : new Color(input.getRGB(0, 0)));
        g.fillRect(0, 0, SIZE, SIZE);
        double scale = (double) SIZE / Math.max(input.getWidth(), input.getHeight());
        int w = Math.max(1, (int) Math.round(input.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(input.getHeight() * scale));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(input, (SIZE - w) / 2, (SIZE - h) / 2, w, h, null);
        g.dispose();

        float[] pixels = new float[SIZE * SIZE];
        float border = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Color c = new Color(image.getRGB(x, y));
                float gray = (c.getRed() + c.getGreen() + c.getBlue()) / (3f * 255);
                pixels[y * SIZE + x] = gray;
                if (x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1) border += gray;
            }
        }
        // В MNIST цифра светлая, а фон тёмный.
        if (border / (4 * SIZE - 4) > 0.5f) {
            for (int i = 0; i < pixels.length; i++) pixels[i] = 1 - pixels[i];
        }
        return Nd4j.create(pixels).reshape(1, pixels.length);
    }

    private static void predict(Path path) throws IOException {
        if (!Files.isRegularFile(MODEL)) throw new IOException("Сначала запустите train");
        MultiLayerNetwork model = MultiLayerNetwork.load(MODEL.toFile(), false);
        System.out.println(model.predict(readImage(path))[0]);
    }
}
