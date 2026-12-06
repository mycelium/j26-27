package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.ConvolutionMode;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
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
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions.LossFunction;

final class MnistModel {
    private static final int BATCH_SIZE = 128;
    private static final int SEED = 42;
    private static final int DIGITS = 10;
    private static final int TRAIN_IMAGES = 60_000;
    private static final int TEST_IMAGES = 10_000;
    private static final Path MODEL_FILE = Path.of("mnist-model.zip").toAbsolutePath();
    private static final Path DATA_DIRECTORY = Path.of("build", "mnist");

    static void train(int epochs) throws IOException {
        System.out.println("Loading the MNIST training set...");
        MnistDataSetIterator training = dataSet(true);
        MultiLayerNetwork model = createModel();
        try {
            for (int epoch = 1; epoch <= epochs; epoch++) {
                System.out.printf("Training epoch %d/%d...%n", epoch, epochs);
                long started = System.nanoTime();
                model.fit(training);
                System.out.printf(Locale.ROOT, "Epoch complete in %.1f seconds.%n",
                        (System.nanoTime() - started) / 1_000_000_000.0);
                training.reset();
            }
        } finally {
            training.close();
        }
        reportAccuracy(model);
        saveModel(model);
        System.out.println("Saved model to " + MODEL_FILE);
    }

    static void evaluate() throws IOException {
        reportAccuracy(loadModel());
    }

    static int predict(Path imageFile) throws IOException {
        float[] pixels = DigitImage.read(imageFile);
        MultiLayerNetwork model = loadModel();
        try (INDArray input = Nd4j.create(pixels).reshape(1, pixels.length)) {
            return model.predict(input)[0];
        }
    }

    private static MultiLayerNetwork createModel() {
        MultiLayerConfiguration configuration = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .convolutionMode(ConvolutionMode.Same)
                .list()
                .layer(new ConvolutionLayer.Builder(3, 3).nOut(8).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(3, 3).nOut(16).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(DIGITS).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(DigitImage.IMAGE_SIZE, DigitImage.IMAGE_SIZE, 1))
                .build();
        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();
        return model;
    }

    private static MnistDataSetIterator dataSet(boolean training) throws IOException {
        Files.createDirectories(DATA_DIRECTORY);
        return new MnistDataSetIterator(BATCH_SIZE, training ? TRAIN_IMAGES : TEST_IMAGES,
                false, training, training, SEED, DATA_DIRECTORY.toFile());
    }

    private static void reportAccuracy(MultiLayerNetwork model) throws IOException {
        System.out.println("Evaluating on the MNIST test set...");
        MnistDataSetIterator test = dataSet(false);
        try {
            Evaluation evaluation = model.evaluate(test);
            int total = evaluation.getNumRowCounter();
            long correct = Math.round(evaluation.accuracy() * total);
            System.out.printf(Locale.ROOT, "Test accuracy: %.2f%% (%d of %d)%n",
                    evaluation.accuracy() * 100, correct, total);
        } finally {
            test.close();
        }
    }

    private static MultiLayerNetwork loadModel() throws IOException {
        if (!Files.isRegularFile(MODEL_FILE)) {
            throw new IOException("Model not found at " + MODEL_FILE + ". Run train first.");
        }
        return ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE.toFile(), false);
    }

    private static void saveModel(MultiLayerNetwork model) throws IOException {
        Path temporary = Files.createTempFile(MODEL_FILE.getParent(), ".mnist-model-", ".tmp");
        try {
            ModelSerializer.writeModel(model, temporary.toFile(), false);
            Files.move(temporary, MODEL_FILE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
