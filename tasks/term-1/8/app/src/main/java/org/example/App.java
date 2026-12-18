package org.example;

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
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class App {

    public static MultiLayerNetwork createModel(int seed) {
        MultiLayerConfiguration configuration = new NeuralNetConfiguration.Builder()
                .seed(seed)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(1)
                        .nOut(16)
                        .activation(Activation.RELU)
                        .build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2)
                        .stride(2, 2)
                        .build())
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(32)
                        .activation(Activation.RELU)
                        .build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2)
                        .stride(2, 2)
                        .build())
                .layer(new DenseLayer.Builder()
                        .nOut(64)
                        .activation(Activation.RELU)
                        .build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(10)
                        .activation(Activation.SOFTMAX)
                        .build())
                .setInputType(InputType.convolutionalFlat(28, 28, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();

        return model;
    }

    // Resize an image to MNIST size and normalize pixels to [0, 1].
    public static float[] imagePixels(BufferedImage source, boolean invert) {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = image.createGraphics();
        g.setColor(invert ? Color.WHITE : Color.BLACK);
        g.fillRect(0, 0, 28, 28);
        g.drawImage(source, 0, 0, 28, 28, null);
        g.dispose();

        float[] pixels = new float[28 * 28];

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int value = image.getRaster().getSample(x, y, 0);

                if (invert) {
                    value = 255 - value;
                }

                pixels[y * 28 + x] = value / 255.0f;
            }
        }

        return pixels;
    }

    public static int predict(MultiLayerNetwork model, String fileName, boolean invert)
            throws IOException {
        BufferedImage image = ImageIO.read(new File(fileName));

        if (image == null) {
            throw new IOException("Cannot read image: " + fileName);
        }

        float[] pixels = imagePixels(image, invert);
        INDArray input = Nd4j.create(pixels).reshape(1, 28 * 28);

        return model.predict(input)[0];
    }

    public static void main(String[] args) throws IOException {
        int seed = 42;
        int batchSize = 64;
        int epochs = 2;

        boolean invertColors = true; // true for dark digits on a white background

        // Sourse files
        String[] imageFiles = {
                "digitZero.png",
                "digitOne.png",
                "digitTwo.png",
                "digitThree.png",
                "digitFour.png",
                "digitFive.png",
                "digitSix.png",
                "digitSeven.png",
                "digitEight.png",
                "digitNine.png"
        };

        if (batchSize < 1 || epochs < 1) {
            throw new IllegalArgumentException("Invalid training settings");
        }

        System.out.println("Loading MNIST...");
        DataSetIterator train = new MnistDataSetIterator(batchSize, true, seed);
        DataSetIterator test = new MnistDataSetIterator(batchSize, false, seed);

        MultiLayerNetwork model = createModel(seed);

        // Train on the training set.
        for (int epoch = 0; epoch < epochs; epoch++) {
            System.out.println("Training epoch " + (epoch + 1) + " / " + epochs);
            train.reset();
            int batches = 0;

            while (train.hasNext()) {
                model.fit(train.next());
                batches++;

                if (batches % 100 == 0) {
                    System.out.println("Batches processed: " + batches);
                }
            }
        }

        test.reset();
        Evaluation evaluation = model.evaluate(test);
        System.out.printf("Accuracy: %.2f%%%n", evaluation.accuracy() * 100);

        for (String fileName : imageFiles) {
            int predicted = predict(model, fileName, invertColors);
            System.out.println(fileName + ": " + predicted);
        }
    }
}
