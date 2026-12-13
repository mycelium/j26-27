package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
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
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class App {
    private static final int SIZE = 28;
    private static final int CLASSES = 10;
    private static final int BATCH_SIZE = 32;
    private static final int EPOCHS = 5;
    private static final int SEED = 123;
    private static final File MODEL_FILE = new File("mnist-model.zip");

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("train")) {
            train();
        } else if (args.length == 2 && args[0].equals("predict")) {
            System.out.println(predict(new File(args[1])));
        }  else if (args.length == 1 && args[0].equals("test")) {
            testSavedModel();
        }
        else {
            System.err.println("Usage: train | predict <image-path>");
        }
    }

    private static MultiLayerNetwork createModel() {
        var config = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.005))
                .list()
                .layer(new ConvolutionLayer.Builder(3, 3)
                        .nOut(32)
                        .activation(Activation.RELU)
                        .build())
                .layer(new SubsamplingLayer.Builder(
                        SubsamplingLayer.PoolingType.MAX, new int[]{2, 2})
                        .stride(2, 2)
                        .build())
                .layer(new DenseLayer.Builder()
                        .nOut(64)
                        .activation(Activation.RELU)
                        .build())
                .layer(new OutputLayer.Builder(
                        LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES)
                        .activation(Activation.SOFTMAX)
                        .build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();

        var model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    private static void train() throws IOException {
        var trainingData = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        var testData = new MnistDataSetIterator(BATCH_SIZE, false, SEED);
        var model = createModel();

        for (int epoch = 1; epoch <= EPOCHS; epoch++) {
            System.out.printf("Training epoch %d/%d%n", epoch, EPOCHS);
            model.fit(trainingData);
            trainingData.reset();
        }

        Evaluation evaluation = model.evaluate(testData);
        System.out.printf(Locale.ROOT, "Test accuracy: %.2f%%%n",
                100 * evaluation.accuracy());
        System.out.println(evaluation.stats());

        ModelSerializer.writeModel(model, MODEL_FILE, false);
        System.out.println("Saved model: " + MODEL_FILE.getAbsolutePath());
    }

    private static int predict(File file) throws IOException {
        if (!MODEL_FILE.isFile()) {
            throw new IOException("Model file not found. Run train first.");
        }

        var model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE);
        INDArray scores = model.output(readDigit(file), false);
        return scores.argMax(1).getInt(0);
    }

    private static void testSavedModel() throws IOException {
    var model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE);
    var testData = new MnistDataSetIterator(BATCH_SIZE, false, SEED);

    Evaluation evaluation = model.evaluate(testData);
    System.out.printf(Locale.ROOT, "Test accuracy: %.2f%%%n",
            100 * evaluation.accuracy());
    System.out.println(evaluation.stats()); 
    }

    private static INDArray readDigit(File file) throws IOException {
        BufferedImage source = ImageIO.read(file);
        if (source == null) {
            throw new IOException("Unsupported image format: " + file);
        }

        double scale = (double) SIZE / Math.max(source.getWidth(), source.getHeight());
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));

        var resized = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, SIZE, SIZE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, (SIZE - width) / 2, (SIZE - height) / 2,
                    width, height, null);
        } finally {
            graphics.dispose();
        }

        float[] pixels = new float[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int rgb = resized.getRGB(x, y);
                int red = (rgb >> 16) & 255;
                int green = (rgb >> 8) & 255;
                int blue = rgb & 255;

                float gray = (0.299f * red + 0.587f * green + 0.114f * blue) / 255f;
                pixels[y * SIZE + x] = 1.0f - gray;
            }
        }

        return Nd4j.createFromArray(pixels).reshape(1, SIZE * SIZE);
    }
}