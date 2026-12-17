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
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** LeNet-style CNN for MNIST: training, evaluation, saving/loading and single-image prediction. */
public final class DigitModel {

    public static final int HEIGHT = 28;
    public static final int WIDTH = 28;
    public static final int CHANNELS = 1;
    public static final int NUM_CLASSES = 10;

    private static final int BATCH_SIZE = 64;
    private static final int SEED = 123;

    private final MultiLayerNetwork network;

    public DigitModel(MultiLayerNetwork network) {
        this.network = network;
    }

    /** Builds a new, untrained CNN: conv-pool-conv-pool-dense-softmax. */
    public static DigitModel build() {
        MultiLayerConfiguration conf = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .updater(new Adam(1e-3))
                .weightInit(WeightInit.XAVIER)
                .l2(1e-4)
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(CHANNELS).nOut(20).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(50).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(500).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(NUM_CLASSES).activation(Activation.SOFTMAX).build())
                // MNIST iterator yields flat 784-vectors; this reshapes them to 1x28x28 for the conv layers
                .setInputType(InputType.convolutionalFlat(HEIGHT, WIDTH, CHANNELS))
                .build();

        MultiLayerNetwork net = new MultiLayerNetwork(conf);
        net.init();
        return new DigitModel(net);
    }

    public static DigitModel load(File file) throws IOException {
        return new DigitModel(ModelSerializer.restoreMultiLayerNetwork(file, false));
    }

    public void save(File file) throws IOException {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        ModelSerializer.writeModel(network, file, false);
    }

    /** Trains on the 60,000 MNIST training images and prints test accuracy after each epoch. */
    public void train(int epochs) throws IOException {
        DataSetIterator trainData = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        network.setListeners(new ScoreIterationListener(100));
        for (int epoch = 1; epoch <= epochs; epoch++) {
            network.fit(trainData);
            trainData.reset();
            Evaluation eval = evaluate();
            System.out.printf("Epoch %d/%d finished, test accuracy: %.2f%%%n",
                    epoch, epochs, eval.accuracy() * 100);
        }
    }

    /** Evaluates on the 10,000 MNIST test images. */
    public Evaluation evaluate() throws IOException {
        DataSetIterator testData = new MnistDataSetIterator(BATCH_SIZE, false, SEED);
        return network.evaluate(testData);
    }

    /** Returns the 10 class probabilities for a 28x28 image. */
    public float[] probabilities(BufferedImage image) {
        INDArray input = ImagePreprocessor.toInput(image);
        return network.output(input, false).toFloatVector();
    }

    /** Returns the predicted digit (0-9) for the given image. */
    public int predict(BufferedImage image) {
        float[] p = probabilities(image);
        int best = 0;
        for (int i = 1; i < p.length; i++) {
            if (p[i] > p[best]) {
                best = i;
            }
        }
        return best;
    }

    public MultiLayerNetwork network() {
        return network;
    }

    /** Converts arbitrary images to the 1x784 row vector the network expects (MNIST format). */
    static final class ImagePreprocessor {
        private ImagePreprocessor() {
        }

        static INDArray toInput(BufferedImage source) {
            float[] pixels = toPixels(source);
            return Nd4j.create(pixels, new long[] {1, (long) WIDTH * HEIGHT});
        }

        /**
         * Grayscale, resize to 28x28, scale to [0,1]. MNIST digits are light on a dark
         * background, so images that are mostly bright (dark digit on paper) are inverted.
         */
        static float[] toPixels(BufferedImage source) {
            BufferedImage gray = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_BYTE_GRAY);
            var g = gray.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, WIDTH, HEIGHT, null);
            g.dispose();

            float[] pixels = new float[WIDTH * HEIGHT];
            double sum = 0;
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    int v = gray.getRaster().getSample(x, y, 0);
                    pixels[y * WIDTH + x] = v / 255f;
                    sum += v / 255f;
                }
            }
            if (sum / pixels.length > 0.5) {
                for (int i = 0; i < pixels.length; i++) {
                    pixels[i] = 1f - pixels[i];
                }
            }
            return pixels;
        }
    }
}
