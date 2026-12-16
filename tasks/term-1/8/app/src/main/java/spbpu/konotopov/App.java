package spbpu.konotopov;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class App {
    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            System.err.println("Укажите путь к одному изображению с цифрой.");
            return;
        }

        File file = new File("mnist.zip");
        MultiLayerNetwork model;
        if (args.length == 0 || !file.isFile()) {
            model = train();
            model.save(file, false);
        } else {
            model = MultiLayerNetwork.load(file, false);
        }

        if (args.length == 1) {
            INDArray image = readImage(new File(args[0]));
            System.out.println("Цифра: " + model.predict(image)[0]);
        }
    }

    private static MultiLayerNetwork train() throws IOException {
        final int seed = 5;
        System.out.println("Обучение на MNIST...");
        var config = new NeuralNetConfiguration.Builder()
                .seed(seed)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(12).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MCXENT)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(28, 28, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        model.fit(new MnistDataSetIterator(128, true, seed));

        var test = new MnistDataSetIterator(128, false, seed);
        System.out.printf("Точность: %.2f%%%n", model.evaluate(test).accuracy() * 100);
        return model;
    }

    static INDArray readImage(File file) throws IOException {
        BufferedImage source = ImageIO.read(file);
        if (source == null) {
            throw new IOException("Не удалось прочитать изображение: " + file);
        }

        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(source, 0, 0, 28, 28, Color.WHITE, null);
        graphics.dispose();

        float[] pixels = image.getRaster().getSamples(0, 0, 28, 28, 0, new float[28 * 28]);
        boolean whiteBackground = pixels[0] > 127;
        for (int i = 0; i < pixels.length; i++) {
            if (whiteBackground) {
                pixels[i] = 255 - pixels[i];
            }
            pixels[i] /= 255;
        }
        return Nd4j.create(pixels).reshape(1, 28 * 28);
    }
}
