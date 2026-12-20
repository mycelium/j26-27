package org.demakov;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

public class DigitClassifier {
    private static final int SEED = 42;
    private static final int BATCH_SIZE = 128;
    private static final int EPOCHS = 5;

    private final MultiLayerNetwork network;

    private DigitClassifier(MultiLayerNetwork network) {
        this.network = network;
    }

    static DigitClassifier create() {
        var config = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .weightInit(WeightInit.RELU)
                .activation(Activation.RELU)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(12).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(24).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MCXENT)
                        .activation(Activation.SOFTMAX).nOut(10).build())
                .setInputType(InputType.convolutionalFlat(DigitImage.SIZE, DigitImage.SIZE, 1))
                .build();

        MultiLayerNetwork network = new MultiLayerNetwork(config);
        network.init();
        return new DigitClassifier(network);
    }

    void train() throws IOException {
        var training = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        for (int epoch = 1; epoch <= EPOCHS; epoch++) {
            System.err.printf("Эпоха %d из %d%n", epoch, EPOCHS);
            if (epoch > 1) {
                training.reset();
            }
            network.fit(training);
        }
    }

    void evaluate() throws IOException {
        var test = new MnistDataSetIterator(BATCH_SIZE, false, SEED);
        Evaluation evaluation = network.evaluate(test);
        int total = evaluation.getNumRowCounter();
        long correct = Math.round(evaluation.accuracy() * total);
        System.out.printf(Locale.US, "Точность на MNIST: %.2f%% (%d из %d)%n",
                evaluation.accuracy() * 100, correct, total);
    }

    int predict(float[] pixels) {
        return network.predict(Nd4j.createFromArray(pixels).reshape(1, pixels.length))[0];
    }

    void save(Path path) throws IOException {
        network.save(path.toFile(), false);
    }

    static DigitClassifier load(Path path) throws IOException {
        return new DigitClassifier(MultiLayerNetwork.load(path.toFile(), false));
    }
}
