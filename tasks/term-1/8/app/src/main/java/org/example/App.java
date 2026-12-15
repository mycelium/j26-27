package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App {
    static final int SIZE = 28;
    static final File MODEL = new File("mnist.zip");

    static MultiLayerNetwork createModel() {
        MultiLayerConfiguration config = new NeuralNetConfiguration.Builder()
                .seed(123)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(1).nOut(12).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    static void train() throws IOException {
        System.out.println("Загрузка MNIST");
        MnistDataSetIterator train = new MnistDataSetIterator(128, true, 123);
        MultiLayerNetwork model = createModel();

        for (int epoch = 1; epoch <= 2; epoch++) {
            System.out.println("Эпоха " + epoch + " из 2");
            model.fit(train);
            train.reset();
        }

        evaluate(model);
        ModelSerializer.writeModel(model, MODEL, false);
        System.out.println("Модель сохранена в mnist.zip");
    }

    static void evaluate(MultiLayerNetwork model) throws IOException {
        MnistDataSetIterator test = new MnistDataSetIterator(128, false, 123);
        Evaluation result = model.evaluate(test);
        System.out.printf("Точность на тестовых данных: %.2f%%%n", result.accuracy() * 100);
    }

    static float brightness(BufferedImage image, int x, int y) {
        Color color = new Color(image.getRGB(x, y), true);
        int sum = color.getRed() + color.getGreen() + color.getBlue();
        float value = sum / (3.0f * 255);
        float alpha = color.getAlpha() / 255.0f;
        return value * alpha + (1 - alpha);
    }

    static float[] pixels(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        float[][] ink = new float[height][width];
        float corners = brightness(image, 0, 0) + brightness(image, width - 1, 0)
                + brightness(image, 0, height - 1) + brightness(image, width - 1, height - 1);
        boolean whiteBackground = corners > 2;

        int left = width;
        int right = -1;
        int top = height;
        int bottom = -1;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float value = brightness(image, x, y);
                if (whiteBackground) {
                    value = 1 - value;
                }
                ink[y][x] = value;
                if (value > 0.3f) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left) {
            throw new IllegalArgumentException("На изображении нет цифры");
        }

        int w = right - left + 1;
        int h = bottom - top + 1;
        double scale = 20.0 / Math.max(w, h);
        int newWidth = Math.max(1, (int) Math.round(w * scale));
        int newHeight = Math.max(1, (int) Math.round(h * scale));
        float[][] small = new float[newHeight][newWidth];

        for (int y = 0; y < newHeight; y++) {
            int y1 = top + y * h / newHeight;
            int y2 = Math.max(y1 + 1, top + (y + 1) * h / newHeight);
            for (int x = 0; x < newWidth; x++) {
                int x1 = left + x * w / newWidth;
                int x2 = Math.max(x1 + 1, left + (x + 1) * w / newWidth);
                float sum = 0;
                for (int row = y1; row < y2; row++) {
                    for (int col = x1; col < x2; col++) {
                        sum += ink[row][col];
                    }
                }
                small[y][x] = sum / ((y2 - y1) * (x2 - x1));
            }
        }
        return center(small);
    }

    static float[] center(float[][] small) {
        int h = small.length;
        int w = small[0].length;
        double mass = 0;
        double sumX = 0;
        double sumY = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                mass += small[y][x];
                sumX += x * small[y][x];
                sumY += y * small[y][x];
            }
        }
        int dx = (int) Math.round((SIZE - 1) / 2.0 - sumX / mass);
        int dy = (int) Math.round((SIZE - 1) / 2.0 - sumY / mass);
        dx = Math.max(0, Math.min(dx, SIZE - w));
        dy = Math.max(0, Math.min(dy, SIZE - h));

        float[] data = new float[SIZE * SIZE];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                data[(y + dy) * SIZE + x + dx] = small[y][x];
            }
        }
        return data;
    }

    static int predict(MultiLayerNetwork model, File file) throws IOException {
        BufferedImage image = ImageIO.read(file);
        if (image == null) {
            throw new IOException("Не удалось прочитать изображение");
        }
        float[] data = pixels(image);
        INDArray input = Nd4j.create(data).reshape(1, data.length);
        int[] predictions = model.predict(input);
        return predictions[0];
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Укажите train, test или пути к картинкам");
            return;
        }

        String command = args[0];
        if (args.length > 1 && (command.equals("train") || command.equals("test"))) {
            System.out.println("Команды train и test запускаются отдельно");
            return;
        }
        if (command.equals("train")) {
            train();
            return;
        }

        if (!MODEL.isFile()) {
            throw new IOException("Сначала запустите обучение с аргументом train");
        }

        MultiLayerNetwork model = ModelSerializer.restoreMultiLayerNetwork(MODEL, false);
        if (command.equals("test")) {
            evaluate(model);
        } else {
            for (String path : args) {
                File image = new File(path);
                int digit = predict(model, image);
                System.out.println(path + " -> " + digit);
            }
        }
    }
}
