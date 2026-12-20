
package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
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
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App {

    static final int SIZE = 28;
    static final int CLASSES = 10;
    static final int SEED = 42;
    static final int BATCH_SIZE = 64;
    static final int DEFAULT_EPOCHS = 5;
    static final int DIGIT_SIZE = 20;

    static final float INK_THRESHOLD = 0.3f;
    static final double BACKGROUND_THRESHOLD = 0.5;
    static final double LEARNING_RATE = 0.001;

    static final File MODEL_FILE = new File("model.zip");

    static MultiLayerNetwork createModel() {
        MultiLayerConfiguration config = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(LEARNING_RATE))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)          // 28x28x1 - 24x24x20
                        .nIn(1).nOut(20).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())    // 12x12x20
                .layer(new ConvolutionLayer.Builder(5, 5)          // 8x8x50
                        .nOut(50).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())    // 4x4x50
                .layer(new DenseLayer.Builder().nOut(256).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    static void train(int epochs) throws IOException {
        MnistDataSetIterator trainData = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        MnistDataSetIterator testData = new MnistDataSetIterator(BATCH_SIZE, false, SEED);

        MultiLayerNetwork model = createModel();
        System.out.println(model.summary());

        for (int epoch = 1; epoch <= epochs; epoch++) {
            System.out.printf("Epoch %d of %d%n", epoch, epochs);
            model.fit(trainData);
            trainData.reset();
        }

        Evaluation evaluation = model.evaluate(testData);
        System.out.printf("Test accuracy: %.2f%%%n", evaluation.accuracy() * 100);
        System.out.println(evaluation.stats());

        ModelSerializer.writeModel(model, MODEL_FILE, false);
        System.out.println("Model saved to " + MODEL_FILE.getAbsolutePath());
    }

    static int predict(MultiLayerNetwork model, File file) throws IOException {
        BufferedImage image = ImageIO.read(file);

        if (image == null) {
            throw new IOException("Could not read image " + file);
        }

        float[] data = pixels(image);

        INDArray probabilities = model.output(
                Nd4j.create(new float[][]{data}), false);

        int digit = probabilities.argMax(1).getInt(0);
        double confidence = probabilities.getDouble(0, digit);

        System.out.printf("Confidence: %.2f%%%n", confidence * 100);

        return digit;
    }

    static boolean hasLightBackground(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();

        double sum = 0;
        int count = 0;

        for (int x = 0; x < width; x++) {
            sum += brightness(image.getRGB(x, 0));
            sum += brightness(image.getRGB(x, height - 1));
            count += 2;
        }

        for (int y = 1; y < height - 1; y++) {
            sum += brightness(image.getRGB(0, y));
            sum += brightness(image.getRGB(width - 1, y));
            count += 2;
        }

        return sum / count > BACKGROUND_THRESHOLD;
    }

    static float[] pixels(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();

        boolean whiteBackground = hasLightBackground(image);

        float[][] ink = new float[h][w];
        int left = w, right = -1, top = h, bottom = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float v = brightness(image.getRGB(x, y));
                ink[y][x] = whiteBackground ? 1 - v : v;

                if (ink[y][x] > INK_THRESHOLD) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }

        if (right < left) {
            throw new IllegalArgumentException("No digit found in the image");
        }

        int cw = right - left + 1;
        int ch = bottom - top + 1;

        double scale = (double) DIGIT_SIZE / Math.max(cw, ch);

        int nw = Math.max(1, (int) Math.round(cw * scale));
        int nh = Math.max(1, (int) Math.round(ch * scale));

        float[] data = new float[SIZE * SIZE];

        for (int y = 0; y < nh; y++) {
            int y1 = top + y * ch / nh;
            int y2 = Math.max(y1 + 1, top + (y + 1) * ch / nh);

            for (int x = 0; x < nw; x++) {
                int x1 = left + x * cw / nw;
                int x2 = Math.max(x1 + 1, left + (x + 1) * cw / nw);

                float sum = 0;

                for (int r = y1; r < y2; r++) {
                    for (int c = x1; c < x2; c++) {
                        sum += ink[r][c];
                    }
                }

                data[(y + (SIZE - nh) / 2) * SIZE + x + (SIZE - nw) / 2] =
                        sum / ((y2 - y1) * (x2 - x1));
            }
        }

        return data;
    }

    static float brightness(int argb) {
        float a = (argb >>> 24) / 255f;

        float gray = (0.299f * ((argb >> 16) & 255)
                + 0.587f * ((argb >> 8) & 255)
                + 0.114f * (argb & 255)) / 255f;

        return gray * a + (1 - a);
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("train")) {
            train(args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_EPOCHS);

        } else if (args.length > 1 && args[0].equals("predict")) {
            if (!MODEL_FILE.isFile()) {
                throw new IOException("Train the model first: run the train command");
            }

            MultiLayerNetwork model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE, false);

            for (int i = 1; i < args.length; i++) {
                try {
                    System.out.println(args[i] + " -> " + predict(model, new File(args[i])));
                } catch (IOException | IllegalArgumentException e) {
                    System.out.println(args[i] + " -> error: " + e.getMessage());
                }
            }

        } else {
            System.out.println("Usage: train [epochs] | predict <image> [<image> ...]");
        }
    }
}
