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
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class App {
    private static final int IMAGE_HEIGHT = 28;
    private static final int IMAGE_WIDTH = 28;
    private static final int CHANNELS = 1;
    private static final int NUM_CLASSES = 10;
    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 5;
    private static final int SEED = 12345;
    private static final File MODEL_FILE = new File("mnist-cnn.zip");

    public String getGreeting() {
        return "Hello World!";
    }

    public static void main(String[] args) throws IOException {
        boolean retrain = false;
        String imagePath = "digit.png";

        for (String arg : args) {
            if ("--retrain".equalsIgnoreCase(arg)) {
                retrain = true;
            } else {
                imagePath = arg;
            }
        }

        DataSetIterator mnistTest = new MnistDataSetIterator(BATCH_SIZE, false, SEED);
        MultiLayerNetwork model;

        if (MODEL_FILE.exists() && !retrain) {
            model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE);
        } else {
            DataSetIterator mnistTrain = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
            model = new MultiLayerNetwork(buildCnnConfig());
            model.init();
            model.fit(mnistTrain, EPOCHS);
            ModelSerializer.writeModel(model, MODEL_FILE, true);
        }

        Evaluation eval = model.evaluate(mnistTest);
        System.out.printf(Locale.US, "Accuracy: %.4f (%.2f%%)%n", eval.accuracy(), eval.accuracy() * 100.0);

        File inputFile = new File(imagePath);
        if (!inputFile.exists()) {
            System.out.println("Input image not found: " + inputFile.getAbsolutePath());
            return;
        }

        INDArray imageVector = loadAndPreprocessImage(inputFile);
        INDArray probabilities = model.output(imageVector, false);
        int predictedDigit = Nd4j.argMax(probabilities, 1).getInt(0);
        double confidence = probabilities.getDouble(0, predictedDigit) * 100.0;

        System.out.printf(Locale.US, "Predicted digit: %d (confidence: %.2f%%)%n", predictedDigit, confidence);
    }

    private static MultiLayerConfiguration buildCnnConfig() {
        return new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .l2(0.0005)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(new ExponentialSchedule(ScheduleType.EPOCH, 0.001, 0.85)))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(CHANNELS)
                        .stride(1, 1)
                        .nOut(32)
                        .activation(Activation.RELU)
                        .build())
                .layer(new BatchNormalization.Builder().build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2)
                        .stride(2, 2)
                        .build())
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .stride(1, 1)
                        .nOut(64)
                        .activation(Activation.RELU)
                        .build())
                .layer(new BatchNormalization.Builder().build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2)
                        .stride(2, 2)
                        .build())
                .layer(new DenseLayer.Builder()
                        .activation(Activation.RELU)
                        .nOut(256)
                        .dropOut(0.5)
                        .build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(NUM_CLASSES)
                        .activation(Activation.SOFTMAX)
                        .build())
                .setInputType(InputType.convolutionalFlat(IMAGE_HEIGHT, IMAGE_WIDTH, CHANNELS))
                .build();
    }

    private static INDArray loadAndPreprocessImage(File imageFile) throws IOException {
        BufferedImage original = ImageIO.read(imageFile);
        if (original == null) {
            throw new IOException("Unsupported or unreadable image format: " + imageFile.getAbsolutePath());
        }

        int w = original.getWidth();
        int h = original.getHeight();

        // Перевод в градации серого на белом фоне (корректно обрабатывает прозрачность PNG)
        BufferedImage grayImg = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D gGray = grayImg.createGraphics();
        gGray.setColor(Color.WHITE);
        gGray.fillRect(0, 0, w, h);
        gGray.drawImage(original, 0, 0, null);
        gGray.dispose();

        // Определяем полярность фона по краям изображения
        double borderSum = 0.0;
        int borderCount = 0;
        for (int x = 0; x < w; x++) {
            borderSum += grayImg.getRaster().getSample(x, 0, 0);
            borderSum += grayImg.getRaster().getSample(x, h - 1, 0);
            borderCount += 2;
        }
        for (int y = 1; y < h - 1; y++) {
            borderSum += grayImg.getRaster().getSample(0, y, 0);
            borderSum += grayImg.getRaster().getSample(w - 1, y, 0);
            borderCount += 2;
        }
        boolean invert = (borderSum / borderCount) > 127.0;

        // Строим инвертированное изображение (белая цифра на чёрном фоне) и ищем её границы
        BufferedImage normalizedSource = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int val = grayImg.getRaster().getSample(x, y, 0);
                int intensity = invert ? (255 - val) : val;
                normalizedSource.getRaster().setSample(x, y, 0, intensity);
                if (intensity > 25) {
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                }
            }
        }

        BufferedImage canvas = new BufferedImage(IMAGE_WIDTH, IMAGE_HEIGHT, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D gCanvas = canvas.createGraphics();
        gCanvas.setColor(Color.BLACK);
        gCanvas.fillRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
        gCanvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        if (maxX >= minX && maxY >= minY) {
            int cropW = maxX - minX + 1;
            int cropH = maxY - minY + 1;
            BufferedImage cropped = normalizedSource.getSubimage(minX, minY, cropW, cropH);

            // Масштабируем с сохранением пропорций в область 20x20
            double scale = 20.0 / Math.max(cropW, cropH);
            int targetW = Math.max(1, (int) Math.round(cropW * scale));
            int targetH = Math.max(1, (int) Math.round(cropH * scale));

            BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_BYTE_GRAY);
            Graphics2D gScaled = scaled.createGraphics();
            gScaled.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            gScaled.drawImage(cropped, 0, 0, targetW, targetH, null);
            gScaled.dispose();

            // Вычисляем центр масс масштабированной цифры
            double sumMass = 0.0, sumX = 0.0, sumY = 0.0;
            for (int y = 0; y < targetH; y++) {
                for (int x = 0; x < targetW; x++) {
                    double m = scaled.getRaster().getSample(x, y, 0);
                    sumMass += m;
                    sumX += x * m;
                    sumY += y * m;
                }
            }

            int offsetX;
            int offsetY;
            if (sumMass > 0) {
                double cx = sumX / sumMass;
                double cy = sumY / sumMass;
                offsetX = (int) Math.round(IMAGE_WIDTH / 2.0 - cx);
                offsetY = (int) Math.round(IMAGE_HEIGHT / 2.0 - cy);
                offsetX = Math.max(0, Math.min(IMAGE_WIDTH - targetW, offsetX));
                offsetY = Math.max(0, Math.min(IMAGE_HEIGHT - targetH, offsetY));
            } else {
                offsetX = (IMAGE_WIDTH - targetW) / 2;
                offsetY = (IMAGE_HEIGHT - targetH) / 2;
            }

            gCanvas.drawImage(scaled, offsetX, offsetY, null);
        } else {
            gCanvas.drawImage(normalizedSource, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, null);
        }
        gCanvas.dispose();

        double[] pixels = new double[IMAGE_HEIGHT * IMAGE_WIDTH];
        for (int y = 0; y < IMAGE_HEIGHT; y++) {
            for (int x = 0; x < IMAGE_WIDTH; x++) {
                pixels[y * IMAGE_WIDTH + x] = canvas.getRaster().getSample(x, y, 0) / 255.0;
            }
        }

        return Nd4j.create(pixels, new int[]{1, IMAGE_HEIGHT * IMAGE_WIDTH});
    }
}