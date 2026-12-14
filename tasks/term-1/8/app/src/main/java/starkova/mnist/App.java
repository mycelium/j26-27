package starkova.mnist;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import javax.imageio.ImageIO;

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
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions.LossFunction;

public final class App {
    private static final int SIDE = 28;
    private static final int PIXELS = SIDE * SIDE;
    private static final int CLASSES = 10;
    private static final int BATCH_SIZE = 64;
    private static final int TRAIN_SIZE = 60_000;
    private static final int TEST_SIZE = 10_000;
    private static final String MNIST_URL = "https://storage.googleapis.com/cvdf-datasets/mnist/";

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length >= 2 && args.length <= 3 && args[0].equals("train")) {
            int epochs = args.length == 3 ? Integer.parseInt(args[2]) : 3;
            if (epochs < 1) {
                throw new IllegalArgumentException("Epoch count must be positive.");
            }
            train(Path.of(args[1]), epochs);
        } else if (args.length == 3 && args[0].equals("predict")) {
            var image = ImageIO.read(Path.of(args[2]).toFile());
            if (image == null) {
                throw new IOException("Unsupported image format: " + args[2]);
            }
            var model = ModelSerializer.restoreMultiLayerNetwork(Path.of(args[1]).toFile(), false);
            var input = Nd4j.create(imagePixels(image)).reshape(1, 1, SIDE, SIDE);
            int digit = model.output(input, false).argMax(1).getInt(0);
            System.out.println("Predicted digit: " + digit);
        } else {
            System.out.println("Usage: app train <model.zip> [epochs]");
            System.out.println("       app predict <model.zip> <image.png>");
        }
    }

    static MultiLayerNetwork createModel() {
        var config = new NeuralNetConfiguration.Builder()
                .seed(42)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(8).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(3, 3)
                        .nOut(16).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(32).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutional(SIDE, SIDE, 1))
                .build();
        var model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    private static void train(Path output, int epochs) throws IOException, InterruptedException {
        Path cache = Path.of(System.getProperty("user.home"), ".cache", "starkova-mnist");
        Path trainImages = download(cache, "train-images-idx3-ubyte.gz");
        Path trainLabels = download(cache, "train-labels-idx1-ubyte.gz");
        Path testImages = download(cache, "t10k-images-idx3-ubyte.gz");
        Path testLabels = download(cache, "t10k-labels-idx1-ubyte.gz");

        var model = createModel();
        for (int epoch = 1; epoch <= epochs; epoch++) {
            runBatches(model, trainImages, trainLabels, TRAIN_SIZE, null);
            System.out.printf("Epoch %d/%d: trained on %d images.%n", epoch, epochs, TRAIN_SIZE);
        }
        var evaluation = new Evaluation(CLASSES);
        runBatches(model, testImages, testLabels, TEST_SIZE, evaluation);
        System.out.printf(Locale.ROOT, "Test accuracy (%d images): %.2f%%%n",
                TEST_SIZE, 100 * evaluation.accuracy());
        Files.createDirectories(output.toAbsolutePath().getParent());
        ModelSerializer.writeModel(model, output.toFile(), false);
        System.out.println("Model saved to: " + output.toAbsolutePath());
    }

    private static void runBatches(MultiLayerNetwork model, Path imageFile, Path labelFile,
                                   int count, Evaluation evaluation) throws IOException {
        try (var images = openGzip(imageFile); var labels = openGzip(labelFile)) {
            if (images.readInt() != 2051 || images.readInt() != count
                    || images.readInt() != SIDE || images.readInt() != SIDE
                    || labels.readInt() != 2049 || labels.readInt() != count) {
                throw new IOException("Invalid MNIST file headers: " + imageFile + ", " + labelFile);
            }
            for (int offset = 0; offset < count; offset += BATCH_SIZE) {
                int size = Math.min(BATCH_SIZE, count - offset);
                byte[] bytes = new byte[size * PIXELS];
                images.readFully(bytes);
                float[] pixels = new float[bytes.length];
                for (int i = 0; i < bytes.length; i++) {
                    pixels[i] = Byte.toUnsignedInt(bytes[i]) / 255.0f;
                }
                float[] targets = new float[size * CLASSES];
                for (int i = 0; i < size; i++) {
                    int digit = labels.readUnsignedByte();
                    if (digit >= CLASSES) {
                        throw new IOException("Invalid MNIST label: " + digit);
                    }
                    targets[i * CLASSES + digit] = 1;
                }
                var input = Nd4j.create(pixels).reshape(size, 1, SIDE, SIDE);
                var expected = Nd4j.create(targets).reshape(size, CLASSES);
                if (evaluation == null) {
                    model.fit(input, expected);
                } else {
                    evaluation.eval(expected, model.output(input, false));
                }
            }
        }
    }

    private static DataInputStream openGzip(Path path) throws IOException {
        var input = Files.newInputStream(path);
        try {
            return new DataInputStream(new GZIPInputStream(input));
        } catch (IOException e) {
            input.close();
            throw e;
        }
    }

    private static Path download(Path cache, String name) throws IOException, InterruptedException {
        Path target = cache.resolve(name);
        if (Files.isRegularFile(target)) {
            return target;
        }
        Files.createDirectories(cache);
        Path temporary = Files.createTempFile(cache, name, ".part");
        System.out.println("Downloading MNIST: " + name);
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create(MNIST_URL + name))
                    .timeout(Duration.ofMinutes(2)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofFile(temporary));
            if (response.statusCode() != 200) {
                throw new IOException("MNIST download failed (HTTP " + response.statusCode() + "): " + name);
            }
            return Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    static float[] imagePixels(BufferedImage source) {
        var resized = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB);
        var graphics = resized.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, SIDE, SIDE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, SIDE, SIDE, null);
        } finally {
            graphics.dispose();
        }

        float[] pixels = new float[PIXELS];
        float border = 0;
        int borderCount = 0;
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                int rgb = resized.getRGB(x, y);
                int red = (rgb >> 16) & 255;
                int green = (rgb >> 8) & 255;
                int blue = rgb & 255;
                float gray = (0.299f * red + 0.587f * green + 0.114f * blue) / 255;
                pixels[y * SIDE + x] = gray;
                if (x == 0 || y == 0 || x == SIDE - 1 || y == SIDE - 1) {
                    border += gray;
                    borderCount++;
                }
            }
        }
        // MNIST uses light digits on a dark background.
        if (border / borderCount > 0.5f) {
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = 1 - pixels[i];
            }
        }
        return pixels;
    }
}
