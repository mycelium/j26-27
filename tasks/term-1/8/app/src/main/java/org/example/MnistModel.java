package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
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
    private static final int SEED = 40101;
    private static final int BATCH_SIZE = 128;
    private static final Path MODEL_FILE = Path.of("mnist-model.zip").toAbsolutePath();

    static void train(int epochs) throws IOException {
        MultiLayerNetwork model = create();
        MnistDataSetIterator training = MnistData.open(BATCH_SIZE, true, SEED);
        try {
            for (int epoch = 1; epoch <= epochs; epoch++) {
                long start = System.nanoTime();
                System.out.printf("Training epoch %d/%d on 60000 images%n", epoch, epochs);
                model.fit(training);
                System.out.printf(Locale.ROOT, "Epoch completed in %.1f s%n",
                        (System.nanoTime() - start) / 1e9);
                training.reset();
            }
        } finally {
            training.close();
        }
        save(model);
        System.out.println("Saved model to " + MODEL_FILE);
        reportAccuracy(model);
    }

    static void evaluate() throws IOException {
        reportAccuracy(load());
    }

    static int predict(Path path, int epochsIfMissing) throws IOException {
        float[] pixels = DigitImage.read(path);
        if (epochsIfMissing > 0 && !Files.isRegularFile(MODEL_FILE)) {
            train(epochsIfMissing);
        }
        MultiLayerNetwork model = load();
        try (INDArray input = Nd4j.create(pixels, 1, pixels.length)) {
            return model.predict(input)[0];
        }
    }

    private static MultiLayerNetwork create() {
        var configuration = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(8).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(3, 3).nOut(16).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(48).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(DigitImage.SIZE, DigitImage.SIZE, 1))
                .build();
        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();
        return model;
    }

    private static void reportAccuracy(MultiLayerNetwork model) throws IOException {
        MnistDataSetIterator test = MnistData.open(BATCH_SIZE, false, SEED);
        try {
            Evaluation evaluation = model.evaluate(test);
            int total = evaluation.getNumRowCounter();
            System.out.printf(Locale.ROOT, "Test accuracy: %.2f%% (%d of %d)%n",
                    evaluation.accuracy() * 100, Math.round(evaluation.accuracy() * total), total);
        } finally {
            test.close();
        }
    }

    private static MultiLayerNetwork load() throws IOException {
        if (!Files.isRegularFile(MODEL_FILE)) {
            throw new IOException("Model is missing. Run train first.");
        }
        return ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE.toFile(), false);
    }

    private static void save(MultiLayerNetwork model) throws IOException {
        Path temporary = Files.createTempFile(MODEL_FILE.getParent(), ".mnist-model-", ".zip");
        try {
            ModelSerializer.writeModel(model, temporary.toFile(), false);
            Files.move(temporary, MODEL_FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
