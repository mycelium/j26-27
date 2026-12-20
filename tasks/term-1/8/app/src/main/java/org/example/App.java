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
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.io.IOException;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class App {
    public String getGreeting() {
        return "Hello World!";
    }

    private static MultiLayerNetwork createModel() {
        MultiLayerNetwork model = new MultiLayerNetwork(
                new NeuralNetConfiguration.Builder().seed(42).weightInit(WeightInit.XAVIER).updater(new Adam(0.001)).list()
                    .layer(new ConvolutionLayer.Builder(3, 3).nIn(1).nOut(16).activation(Activation.RELU).build())
                    .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                    .layer(new ConvolutionLayer.Builder(3, 3).nOut(32).activation(Activation.RELU).build())
                    .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
                    .layer(new DenseLayer.Builder().nOut(128).activation(Activation.RELU).build())
                    .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD).nOut(10).activation(Activation.SOFTMAX).build())
                    .setInputType(InputType.convolutionalFlat(28, 28, 1)).build()
        );

        model.init();
        return model;
    }

    private static INDArray loadImage(File file) throws IOException {
        BufferedImage image = ImageIO.read(file);
        BufferedImage resized = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);

        Graphics2D g = resized.createGraphics();
        g.drawImage(image, 0, 0, 28, 28, null);
        g.dispose();

        boolean invert = resized.getRaster().getSample(0, 0, 0) > 127;
        float[][] pixels = new float[1][784];

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int value = resized.getRaster().getSample(x, y, 0);
                pixels[0][y * 28 + x] = (invert ? 255 - value : value) / 255.0f;
            }
        }

        return Nd4j.create(pixels);
    }

    public static void main(String[] args) throws IOException {
        MultiLayerNetwork model = createModel();

        MnistDataSetIterator train = new MnistDataSetIterator(64, true, 42);
        MnistDataSetIterator test = new MnistDataSetIterator(64, false, 42);

        model.fit(train, 5);

        Evaluation evaluation = model.evaluate(test);
        System.out.printf("Accuracy: %.4f%n", evaluation.accuracy());

        INDArray input = loadImage(new File(args[0]));
        int predict = model.output(input, false).argMax(1).getInt(0);

        System.out.println("Predicted digit: " + predict);
    }
}
