package org.example;

import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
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
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public class App {
    private static final Path modelDir = Path.of("mnist");
    private static final Path configFile = modelDir.resolve("configuration.json");
    private static final File weightsFile = modelDir.resolve("coefficients.bin").toFile();
    private static final int batchSize = 128;

    private static MultiLayerNetwork createModel() {
        var config = new NeuralNetConfiguration.Builder()
                .seed(42)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(12).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(64).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MCXENT)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutional(28, 28, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    static MultiLayerNetwork loadModel() throws IOException {
        var config = MultiLayerConfiguration.fromJson(Files.readString(configFile));
        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init(Nd4j.readBinary(weightsFile), false);
        return model;
    }

    private static void train() throws IOException {
        Mnist training = new Mnist("train");
        MultiLayerNetwork model = createModel();
        for (int epoch = 1; epoch <= 2; epoch++) {
            for (int start = 0; start < training.size(); start += batchSize) {
                if (start % (batchSize * 100) == 0) {
                    System.out.printf("Epoch %d/2: %d of %d%n", epoch, start, training.size());
                }
                model.fit(training.batch(start, batchSize));
            }
        }
        Files.createDirectories(modelDir);
        Files.writeString(configFile, model.getLayerWiseConfigurations().toJson());
        Nd4j.saveBinary(model.params(), weightsFile);
        evaluate(model);
    }

    private static void evaluate(MultiLayerNetwork model) throws IOException {
        Mnist test = new Mnist("t10k");
        Evaluation evaluation = new Evaluation(10);
        for (int start = 0; start < test.size(); start += batchSize) {
            DataSet batch = test.batch(start, batchSize);
            evaluation.eval(batch.getLabels(), model.output(batch.getFeatures(), false));
        }
        System.out.printf(Locale.US, "Accuracy: %.2f%% (%d/%d)%n",
                evaluation.accuracy() * 100, Math.round(evaluation.accuracy() * test.size()),
                test.size());
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("train")) {
            train();
            return;
        }

        MultiLayerNetwork model = loadModel();
        if (args.length == 1 && args[0].equals("evaluate")) {
            evaluate(model);
            return;
        }

        File image = new File(args.length == 0 ? "data/example.png" : String.join(" ", args));
        int digit = model.output(DigitImage.read(image), false).argMax(1).getInt(0);
        System.out.println("Digit: " + digit);
    }
}
