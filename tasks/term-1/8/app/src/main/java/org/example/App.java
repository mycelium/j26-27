
package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.eval.Evaluation;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App {

    private static final int IMAGE_SIZE = 28;
    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 3;
    private static final int SEED = 12345;

    private static MultiLayerNetwork createModel() {
        MultiLayerConfiguration configuration =
                new NeuralNetConfiguration.Builder()
                        .seed(SEED)
                        .weightInit(WeightInit.XAVIER)
                        .updater(new Adam(0.001))
                        .list()
                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nIn(1)
                                .nOut(20)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())
                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nOut(50)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())
                        .layer(new DenseLayer.Builder()
                                .nOut(500)
                                .activation(Activation.RELU)
                                .build())
                        .layer(new OutputLayer.Builder(
                                LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                                .nOut(10)
                                .activation(Activation.SOFTMAX)
                                .build())
                        .setInputType(InputType.convolutionalFlat(
                                IMAGE_SIZE, IMAGE_SIZE, 1))
                        .build();

        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();
        model.setListeners(new ScoreIterationListener(100));

        return model;
    }

    private static void trainModel(
            MultiLayerNetwork model,
            DataSetIterator trainIterator) {

        for (int epoch = 0; epoch < EPOCHS; epoch++) {
            trainIterator.reset();

            long start = System.currentTimeMillis();

            model.fit(trainIterator);

            long time = System.currentTimeMillis() - start;

            System.out.printf(
                    "Epoch %d/%d completed in %.2f seconds%n",
                    epoch + 1,
                    EPOCHS,
                    time / 1000.0
            );
        }
    }

    private static void evaluateModel(
            MultiLayerNetwork model,
            DataSetIterator testIterator) {

        testIterator.reset();

        Evaluation evaluation = model.evaluate(testIterator);

        System.out.println("\nEvaluation results:");
        System.out.println(evaluation.stats());
        System.out.printf(
                "Accuracy: %.2f%%%n",
                evaluation.accuracy() * 100
        );
    }

    private static INDArray preprocessImage(File file)
            throws IOException {

        BufferedImage original = ImageIO.read(file);

        if (original == null) {
            throw new IOException("Unable to read image: " + file);
        }

        BufferedImage resized = new BufferedImage(
                IMAGE_SIZE,
                IMAGE_SIZE,
                BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D graphics = resized.createGraphics();

        graphics.drawImage(
                original,
                0,
                0,
                IMAGE_SIZE,
                IMAGE_SIZE,
                null
        );

        graphics.dispose();

        INDArray image = Nd4j.zeros(
                1,
                1,
                IMAGE_SIZE,
                IMAGE_SIZE
        );

        for (int y = 0; y < IMAGE_SIZE; y++) {
            for (int x = 0; x < IMAGE_SIZE; x++) {
                int gray = resized.getRaster().getSample(x, y, 0);

                double value = 1.0 - gray / 255.0;

                image.putScalar(
                        new int[]{0, 0, y, x},
                        value
                );
            }
        }

        return image;
    }

    private static void predictImage(
            MultiLayerNetwork model,
            File imageFile) throws IOException {

        if (!imageFile.exists()) {
            System.out.println(
                    "\nImage not found: " + imageFile.getAbsolutePath()
            );
            return;
        }

        INDArray image = preprocessImage(imageFile);

        INDArray output = model.output(image);

        int predictedDigit = output.argMax(1).getInt(0);

        double probability = output.getDouble(0, predictedDigit);

        System.out.println("\nImage prediction:");
        System.out.println("File: " + imageFile.getName());
        System.out.println("Predicted digit: " + predictedDigit);

        System.out.printf(
                "Confidence: %.2f%%%n",
                probability * 100
        );
    }


    public static void main(String[] args) throws Exception {
        File modelFile = new File("mnist-model.zip");

        MultiLayerNetwork model;

        if (modelFile.exists()) {
            System.out.println("Loading saved model...");

            model = ModelSerializer.restoreMultiLayerNetwork(modelFile);
        } else {
            System.out.println("Loading MNIST dataset...");

            DataSetIterator trainIterator =
                    new MnistDataSetIterator(BATCH_SIZE, true, SEED);

            System.out.println("Creating CNN model...");

            model = createModel();

            System.out.println("\nStarting training...");

            trainModel(model, trainIterator);

            ModelSerializer.writeModel(model, modelFile, true);

            System.out.println(
                    "\nModel saved to: " + modelFile.getAbsolutePath()
            );
        }

        System.out.println("\nLoading test dataset...");

        DataSetIterator testIterator =
                new MnistDataSetIterator(1000, false, SEED);

        System.out.println("\nEvaluating model...");

        evaluateModel(model, testIterator);

        File imageFile = new File("digit.png");

        predictImage(model, imageFile);

        System.out.println("\nProgram completed.");
    }

}
