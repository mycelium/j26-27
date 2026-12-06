package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.ConvolutionMode;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.PoolingType;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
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

public class App {

    private static final int SIZE = 28;
    private static final int CLASSES = 10;
    private static final int BATCH_SIZE = 128;
    private static final int TRAIN_EXAMPLES = 60_000;
    private static final int TEST_EXAMPLES = 10_000;
    private static final int SEED = 42;
    private static final int DEFAULT_EPOCHS = 2;
    private static final Path OUTPUT_DIRECTORY = Path.of("build");
    private static final Path DATA_DIRECTORY = OUTPUT_DIRECTORY.resolve("mnist");
    private static final Path MODEL_FILE = OUTPUT_DIRECTORY.resolve("mnist-model.zip");
    private static final Path SAMPLE_FILE = OUTPUT_DIRECTORY.resolve("mnist-sample.png");

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.out.println("Usage: train [epochs] | predict <image>");
        } else if (args[0].equals("train") && args.length <= 2) {
            int epochs = args.length == 2 ? Integer.parseInt(args[1]) : DEFAULT_EPOCHS;
            if (epochs < 1) {
                throw new IllegalArgumentException("The number of epochs must be positive");
            }
            train(epochs);
        } else if (args[0].equals("predict") && args.length == 2) {
            System.out.println(predict(Path.of(args[1])));
        } else {
            throw new IllegalArgumentException("Usage: train [epochs] | predict <image>");
        }
    }

    private static MultiLayerNetwork createModel() {
        var configuration = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.RELU)
                .updater(new Adam(0.001))
                .convolutionMode(ConvolutionMode.Same)
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(8).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(3, 3).nOut(16).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();
        var model = new MultiLayerNetwork(configuration);
        model.init();
        return model;
    }

    private static void train(int epochs) throws IOException {
        Files.createDirectories(DATA_DIRECTORY);
        MultiLayerNetwork model = createModel();
        System.out.println("Loading MNIST training set (60,000 images)...");
        var training = new MnistDataSetIterator(
                BATCH_SIZE, TRAIN_EXAMPLES, false, true, true, SEED, DATA_DIRECTORY.toFile());
        try {
            for (int epoch = 0; epoch < epochs; epoch++) {
                System.out.printf("Training epoch %d/%d%n", epoch + 1, epochs);
                model.fit(training);
                training.reset();
            }
        } finally {
            training.close();
        }

        System.out.println("Evaluating on the MNIST test set (10,000 images)...");
        var test = new MnistDataSetIterator(
                BATCH_SIZE, TEST_EXAMPLES, false, false, false, SEED, DATA_DIRECTORY.toFile());
        try {
            DataSet sample = test.next(1);
            test.reset();
            Evaluation evaluation = model.evaluate(test);
            double accuracy = evaluation.accuracy();
            System.out.printf("Test accuracy: %.2f%% (%d/%d)%n",
                    accuracy * 100, Math.round(accuracy * TEST_EXAMPLES), TEST_EXAMPLES);

            ModelSerializer.writeModel(model, MODEL_FILE.toFile(), false);
            writeSample(sample);
            System.out.println("Saved model to " + MODEL_FILE);
        } finally {
            test.close();
        }
    }

    private static void writeSample(DataSet sample) throws IOException {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        INDArray pixels = sample.getFeatures();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int shade = Math.round(pixels.getFloat(0, y * SIZE + x) * 255);
                image.setRGB(x, y, (shade << 16) | (shade << 8) | shade);
            }
        }
        ImageIO.write(image, "png", SAMPLE_FILE.toFile());
        System.out.printf("Saved test image to %s (label: %d)%n", SAMPLE_FILE,
                sample.getLabels().argMax(1).getInt(0));
    }

    private static int predict(Path path) throws IOException {
        if (!Files.isRegularFile(MODEL_FILE)) {
            throw new IOException("No trained model at " + MODEL_FILE + ". Run the train command first.");
        }
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IOException("Unsupported image format: " + path);
        }
        var model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE.toFile(), false);
        return model.output(imageFeatures(image), false).argMax(1).getInt(0);
    }

    static INDArray imageFeatures(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        float corners = brightness(source.getRGB(0, 0)) + brightness(source.getRGB(width - 1, 0))
                + brightness(source.getRGB(0, height - 1)) + brightness(source.getRGB(width - 1, height - 1));
        boolean lightBackground = corners >= 2.0f;

        double scale = (double) SIZE / Math.max(width, height);
        int scaledWidth = Math.max(1, (int) Math.round(width * scale));
        int scaledHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage resized = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setColor(lightBackground ? Color.WHITE : Color.BLACK);
            graphics.fillRect(0, 0, SIZE, SIZE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, (SIZE - scaledWidth) / 2, (SIZE - scaledHeight) / 2,
                    scaledWidth, scaledHeight, null);
        } finally {
            graphics.dispose();
        }

        float[] pixels = new float[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float value = brightness(resized.getRGB(x, y));
                pixels[y * SIZE + x] = lightBackground ? 1 - value : value;
            }
        }
        return Nd4j.create(pixels).reshape(1, SIZE * SIZE);
    }

    private static float brightness(int argb) {
        int red = (argb >>> 16) & 255;
        int green = (argb >>> 8) & 255;
        int blue = argb & 255;
        float alpha = (argb >>> 24) / 255.0f;
        float gray = (299 * red + 587 * green + 114 * blue) / 255000.0f;
        return 1 - alpha + alpha * gray;
    }
}
