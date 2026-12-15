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
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App {

    static final int SIZE = 28;      // MNIST images are 28 x 28
    static final int BATCH = 64;     // images in one training step
    static final int EPOCHS = 2;     // how many times we go over all training images
    static final File MODEL_FILE = new File("model.zip");

    // the CNN: 2 x (convolution + max pooling), then a dense layer and the output for 10 digits
    static MultiLayerNetwork createModel() {
        MultiLayerConfiguration conf = new NeuralNetConfiguration.Builder()
                .seed(123)
                .updater(new Adam(0.001))
                .weightInit(WeightInit.XAVIER)
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(1).nOut(20).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(50).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder()
                        .nOut(500).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(SIZE, SIZE, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(conf);
        model.init();
        return model;
    }

    // trains the model on 60000 images and checks it on 10000 test images
    static MultiLayerNetwork train() throws IOException {
        System.out.println("Loading MNIST (the first time it is downloaded)...");
        DataSetIterator trainData = new MnistDataSetIterator(BATCH, true, 123);
        DataSetIterator testData = new MnistDataSetIterator(BATCH, false, 123);

        MultiLayerNetwork model = createModel();
        for (int epoch = 1; epoch <= EPOCHS; epoch++) {
            long start = System.currentTimeMillis();
            model.fit(trainData);
            trainData.reset();

            Evaluation eval = model.evaluate(testData);
            testData.reset();
            long seconds = (System.currentTimeMillis() - start) / 1000;
            System.out.printf("Epoch %d: accuracy on test images = %.2f%% (%d s)%n",
                    epoch, eval.accuracy() * 100, seconds);
        }

        Evaluation eval = model.evaluate(testData);
        System.out.println(eval.stats());

        ModelSerializer.writeModel(model, MODEL_FILE, true);
        System.out.println("Model saved to " + MODEL_FILE);

        saveSamples();
        return model;
    }

    // saves some MNIST test images as png files, to try the program on them
    static void saveSamples() throws IOException {
        File dir = new File("samples");
        dir.mkdirs();
        DataSetIterator test = new MnistDataSetIterator(10, false, 123);
        DataSet ds = test.next();
        for (int n = 0; n < 10; n++) {
            INDArray pixels = ds.getFeatures().getRow(n);
            int label = ds.getLabels().getRow(n).argMax().getInt(0);

            BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_BYTE_GRAY);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int gray = (int) (pixels.getDouble(y * SIZE + x) * 255);
                    img.getRaster().setSample(x, y, 0, gray);
                }
            }
            ImageIO.write(img, "png", new File(dir, "test" + n + "_digit" + label + ".png"));
        }
        System.out.println("10 test images saved to the folder samples");
    }

    // picture -> 784 numbers from 0 to 1, like in MNIST (white digit on black)
    static float[] toPixels(BufferedImage picture) {
        BufferedImage small = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = small.createGraphics();
        g.drawImage(picture, 0, 0, SIZE, SIZE, null);
        g.dispose();

        float[] pixels = new float[SIZE * SIZE];
        float sum = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                pixels[y * SIZE + x] = small.getRaster().getSample(x, y, 0) / 255f;
                sum += pixels[y * SIZE + x];
            }
        }

        // MNIST has a white digit on a black background.
        // If the picture is mostly white (black digit on white paper), make it the other way.
        if (sum / pixels.length > 0.5f) {
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = 1 - pixels[i];
            }
        }
        return pixels;
    }

    static int predict(MultiLayerNetwork model, File imageFile) throws IOException {
        BufferedImage picture = ImageIO.read(imageFile);
        if (picture == null) {
            throw new IOException("can not read the image " + imageFile);
        }
        INDArray input = Nd4j.create(new float[][]{toPixels(picture)});
        INDArray output = model.output(input);
        return Nd4j.argMax(output, 1).getInt(0);
    }

    public static void main(String[] args) throws IOException {
        // the model is trained only once, then it is loaded from model.zip
        MultiLayerNetwork model;
        if (MODEL_FILE.exists()) {
            System.out.println("Loading the trained model from " + MODEL_FILE);
            model = ModelSerializer.restoreMultiLayerNetwork(MODEL_FILE);
        } else {
            model = train();
        }

        // input: images with a digit, output: the digit
        for (String name : args) {
            File file = new File(name);
            System.out.println(name + " -> digit " + predict(model, file));
        }
        if (args.length == 0) {
            System.out.println("To find the digit in an image: gradle run --args=\"samples/<file>.png\"");
        }
    }
}
