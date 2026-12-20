
package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.conf.layers.PoolingType;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;

import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.evaluation.classification.Evaluation;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import java.io.File;
import java.io.IOException;

public class App {

    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 3;

    private final MultiLayerNetwork model;

    public App() {

        MultiLayerConfiguration config =
                new NeuralNetConfiguration.Builder()
                        .seed(123)
                        .updater(new Adam(0.001))
                        .list()

                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nIn(1)
                                .nOut(8)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())

                        .layer(new SubsamplingLayer.Builder(PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())

                        .layer(new DenseLayer.Builder()
                                .nOut(32)
                                .activation(Activation.RELU)
                                .build())

                        .layer(new OutputLayer.Builder(
                                LossFunctions.LossFunction.MCXENT)
                                .nOut(10)
                                .activation(Activation.SOFTMAX)
                                .build())

                        .setInputType(
                                InputType.convolutionalFlat(28, 28, 1))
                        .build();

        model = new MultiLayerNetwork(config);
        model.init();
    }

    public void train() throws IOException {

        DataSetIterator trainData =
                new MnistDataSetIterator(BATCH_SIZE, true, 123);

        for (int epoch = 0; epoch < EPOCHS; epoch++) {

            System.out.println("Training epoch " + (epoch + 1));

            model.fit(trainData);
            trainData.reset();

            System.out.println("Epoch completed");
        }
    }

    public int classify(INDArray image) {
        return model.predict(image)[0];
    }

    public int classifyImage(File file) throws IOException {

        BufferedImage original = ImageIO.read(file);

        if (original == null) {
            throw new IOException("Invalid image");
        }

        BufferedImage resized = new BufferedImage(
                28, 28, BufferedImage.TYPE_BYTE_GRAY);

        Graphics2D g = resized.createGraphics();
        g.drawImage(original, 0, 0, 28, 28, null);
        g.dispose();

        float[] pixels = new float[28 * 28];

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {

                pixels[y * 28 + x] =
                        resized.getRaster().getSample(x, y, 0)
                                / 255.0f;
            }
        }

        INDArray image = Nd4j.create(pixels).reshape(1, 784);

        return classify(image);
    }

    public static void main(String[] args) throws IOException {

        App app = new App();

        System.out.println("Loading MNIST and training...");

        app.train();

        DataSetIterator testData =
                new MnistDataSetIterator(BATCH_SIZE, false, 123);
        Evaluation evaluation = app.model.evaluate(testData);

        System.out.printf("Accuracy: %.2f%%%n",
                evaluation.accuracy() * 100);

        if (args.length > 0) {
            int prediction = app.classifyImage(new File(args[0]));

            System.out.println("Predicted digit: " + prediction);

        } else {
            testData.reset();

            DataSet sample = testData.next(1);

            int prediction = app.classify(sample.getFeatures());
            int actual = sample.getLabels().argMax(1).getInt(0);

            System.out.println("Actual digit: " + actual);
            System.out.println("Predicted digit: " + prediction);
        }
    }
}
