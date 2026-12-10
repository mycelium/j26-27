package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.factory.Nd4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class App {
    private static final int CLASS_COUNT = 10;
    private static final int TRAIN_EXAMPLES = 10_000;
    private static final int TEST_EXAMPLES = 2_000;
    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 2;
    private static final long SEED = 42L;
    private static final Path DEFAULT_MODEL = Path.of("artifacts", "mnist-cnn.zip");

    private App() { }

    public static void main(String[] args) throws Exception {
        Config config = Config.parse(args);
        if (config.help()) {
            printUsage();
            return;
        }

        MultiLayerNetwork model;
        if (config.predictOnly()) {
            if (config.image() == null || !Files.isRegularFile(config.model())) {
                throw new IllegalArgumentException(
                        "Prediction-only mode needs an existing model and an image."
                );
            }
            model = ModelSerializer.restoreMultiLayerNetwork(config.model().toFile());
        } else {
            model = MnistCnn.create(config.seed());
            train(model, config);
            evaluate(model, config);
            saveModel(model, config.model());
            System.out.println("Model: " + config.model());
        }

        if (config.image() != null) {
            double[] pixels = DigitImageLoader.readPixels(config.image());
            INDArray input = Nd4j.create(pixels).reshape(1, 1, 28, 28);
            INDArray probabilities = model.output(input, false);
            System.out.println("Predicted digit: " + Nd4j.argMax(probabilities, 1).getInt(0));
        }
    }

    private static void train(MultiLayerNetwork model, Config config) throws Exception {
        for (int epoch = 1; epoch <= config.epochs(); epoch++) {
            MnistDataSetIterator iterator = new MnistDataSetIterator(
                    config.batchSize(),
                    config.trainLimit(),
                    false,
                    true,
                    true,
                    Math.toIntExact(config.seed() + epoch)
            );
            try {
                while (iterator.hasNext()) {
                    var batch = iterator.next();
                    reshapeFeatures(batch);
                    model.fit(batch);
                }
            } finally {
                iterator.close();
            }
            System.out.println("Finished epoch " + epoch + " / " + config.epochs());
        }
    }

    private static void evaluate(MultiLayerNetwork model, Config config) throws Exception {
        MnistDataSetIterator iterator = new MnistDataSetIterator(
                config.batchSize(),
                config.testLimit(),
                false,
                false,
                false,
                Math.toIntExact(config.seed())
        );
        Evaluation evaluation = new Evaluation(CLASS_COUNT);
        try {
            while (iterator.hasNext()) {
                var batch = iterator.next();
                reshapeFeatures(batch);
                evaluation.eval(batch.getLabels(), model.output(batch.getFeatures(), false));
            }
        } finally {
            iterator.close();
        }
        System.out.printf(Locale.ROOT, "Test accuracy: %.2f%%%n", evaluation.accuracy() * 100);
    }

    private static void reshapeFeatures(DataSet batch) {
        INDArray features = batch.getFeatures();
        if (features.rank() == 2) {
            batch.setFeatures(features.reshape(features.size(0), 1, 28, 28));
        }
    }

    private static void saveModel(MultiLayerNetwork model, Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        ModelSerializer.writeModel(model, path.toFile(), true);
    }

    private static void printUsage() {
        System.out.println("Train and evaluate a CNN on MNIST:");
        System.out.println("  app [--epochs N] [--train-limit N] [--test-limit N] [--batch-size N]");
        System.out.println("       [--model FILE] [--image FILE]");
        System.out.println("Predict with a saved model:");
        System.out.println("  app --predict-only --model FILE --image FILE");
    }

    private record Config(
            int epochs,
            int trainLimit,
            int testLimit,
            int batchSize,
            long seed,
            Path model,
            Path image,
            boolean predictOnly,
            boolean help
    ) {
        private static Config parse(String[] args) {
            int epochs = EPOCHS;
            int trainLimit = TRAIN_EXAMPLES;
            int testLimit = TEST_EXAMPLES;
            int batchSize = BATCH_SIZE;
            long seed = SEED;
            Path model = DEFAULT_MODEL;
            Path image = null;
            boolean predictOnly = false;
            boolean help = false;

            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--epochs" -> epochs = parsePositiveInt(args, ++i, "--epochs");
                    case "--train-limit" -> trainLimit = parsePositiveInt(args, ++i, "--train-limit");
                    case "--test-limit" -> testLimit = parsePositiveInt(args, ++i, "--test-limit");
                    case "--batch-size" -> batchSize = parsePositiveInt(args, ++i, "--batch-size");
                    case "--seed" -> seed = Long.parseLong(requireValue(args, ++i, "--seed"));
                    case "--model" -> model = Path.of(requireValue(args, ++i, "--model"));
                    case "--image" -> image = Path.of(requireValue(args, ++i, "--image"));
                    case "--predict-only" -> predictOnly = true;
                    case "--help" -> help = true;
                    default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
                }
            }

            if (trainLimit > 60_000 || testLimit > 10_000) {
                throw new IllegalArgumentException("MNIST has 60,000 training and 10,000 test images.");
            }
            return new Config(
                    epochs, trainLimit, testLimit, batchSize, seed, model, image, predictOnly, help
            );
        }

        private static int parsePositiveInt(String[] args, int index, String option) {
            int value = Integer.parseInt(requireValue(args, index, option));
            if (value <= 0) {
                throw new IllegalArgumentException(option + " must be positive.");
            }
            return value;
        }

        private static String requireValue(String[] args, int index, String option) {
            if (index >= args.length) {
                throw new IllegalArgumentException("Missing value for " + option);
            }
            return args[index];
        }
    }
}
