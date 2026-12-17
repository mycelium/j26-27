package ru.khramov;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import org.deeplearning4j.datasets.fetchers.MnistDataFetcher;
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
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

public class App {
    private static final int SIZE = 28;
    private static final int CLASSES = 10;
    private static final int BATCH_SIZE = 128;
    private static final int DEFAULT_EPOCHS = 3;
    private static final long SEED = 42;
    private static final Path MNIST_CACHE = Path.of("build", "mnist-data");
    private static final String USAGE = """
            Использование:
              train <модель.zip> [эпохи]
              predict <модель.zip> <изображение>
            """;

    public String getGreeting() {
        return USAGE;
    }

    public static void main(String[] args) {
        try {
            new App().run(args);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private void run(String[] args) throws IOException {
        if (args.length == 0 || (args.length == 1 && args[0].equals("--help"))) {
            System.out.print(getGreeting());
            return;
        }

        switch (args[0]) {
            case "train" -> {
                if (args.length < 2 || args.length > 3) {
                    throw new IllegalArgumentException(getGreeting());
                }
                int epochs = args.length == 3 ? parseEpochs(args[2]) : DEFAULT_EPOCHS;
                train(Path.of(args[1]), epochs);
            }
            case "predict" -> {
                if (args.length != 3) {
                    throw new IllegalArgumentException(getGreeting());
                }
                predict(Path.of(args[1]), Path.of(args[2]));
            }
            default -> throw new IllegalArgumentException(getGreeting());
        }
    }

    private static int parseEpochs(String value) {
        try {
            int epochs = Integer.parseInt(value);
            if (epochs > 0) {
                return epochs;
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Число эпох должно быть положительным целым.", e);
        }
        throw new IllegalArgumentException("Число эпох должно быть положительным целым.");
    }

    private static void train(Path modelFile, int epochs) throws IOException {
        Files.createDirectories(MNIST_CACHE);
        int trainingExamples = MnistDataFetcher.NUM_EXAMPLES;
        MultiLayerNetwork model = createModel();
        MnistDataSetIterator training = new MnistDataSetIterator(
                BATCH_SIZE, trainingExamples, false, true, true, SEED, MNIST_CACHE.toFile());
        try {
            long start = System.nanoTime();
            for (int epoch = 0; epoch < epochs; epoch++) {
                model.fit(training);
                training.reset();
                System.out.printf("Завершена эпоха %d из %d%n", epoch + 1, epochs);
            }
            double seconds = (System.nanoTime() - start) / 1e9;
            System.out.printf(Locale.ROOT, "Время обучения: %.1f с%n", seconds);
        } finally {
            training.close();
        }

        int testExamples = MnistDataFetcher.NUM_EXAMPLES_TEST;
        MnistDataSetIterator test = new MnistDataSetIterator(
                BATCH_SIZE, testExamples, false, false, false, SEED, MNIST_CACHE.toFile());
        try {
            Evaluation evaluation = model.evaluate(test);
            int count = evaluation.getNumRowCounter();
            long correct = Math.round(evaluation.accuracy() * count);
            System.out.printf(Locale.ROOT, "Точность на MNIST: %.2f%% (%d из %d)%n",
                    100 * evaluation.accuracy(), correct, count);
        } finally {
            test.close();
        }

        saveModel(model, modelFile);
        System.out.println("Модель сохранена в " + modelFile);
    }

    private static void saveModel(MultiLayerNetwork model, Path modelFile) throws IOException {
        Path destination = modelFile.toAbsolutePath();
        Path directory = Files.createDirectories(destination.getParent());
        Path temporary = Files.createTempFile(directory, "mnist-", ".zip");
        try {
            ModelSerializer.writeModel(model, temporary.toFile(), false);
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static MultiLayerNetwork createModel() {
        MultiLayerConfiguration configuration = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .activation(Activation.RELU)
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(8).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX, new int[] {2, 2})
                        .stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(16).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX, new int[] {2, 2})
                        .stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();
        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();
        return model;
    }

    private static void predict(Path modelFile, Path imageFile) throws IOException {
        MultiLayerNetwork model = ModelSerializer.restoreMultiLayerNetwork(modelFile.toFile(), false);
        int digit = model.predict(DigitImage.read(imageFile, SIZE))[0];
        System.out.println(digit);
    }
}
