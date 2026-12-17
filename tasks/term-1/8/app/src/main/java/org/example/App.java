package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * CLI:
 *   train [epochs]        train the CNN on MNIST (default 3 epochs), print accuracy, save model
 *   evaluate              load saved model and print accuracy on the MNIST test set
 *   predict <image>       print the digit shown in the image (PNG/JPG, any size)
 *   samples [count]       export some MNIST test images as PNG into ./samples for trying predict
 */
public class App {

    static final File MODEL_FILE = new File("model/mnist-cnn.zip");

    public static void main(String[] args) throws Exception {
        String command = args.length > 0 ? args[0] : "help";
        switch (command) {
            case "train" -> train(args.length > 1 ? Integer.parseInt(args[1]) : 3);
            case "evaluate" -> evaluate();
            case "predict" -> {
                if (args.length < 2) {
                    usage();
                    return;
                }
                predict(new File(args[1]));
            }
            case "samples" -> samples(args.length > 1 ? Integer.parseInt(args[1]) : 10);
            default -> usage();
        }
    }

    private static void train(int epochs) throws Exception {
        DigitModel model = DigitModel.build();
        System.out.println(model.network().summary());
        model.train(epochs);

        Evaluation eval = model.evaluate();
        System.out.println(eval.stats());
        System.out.printf("Final test accuracy: %.2f%%%n", eval.accuracy() * 100);

        model.save(MODEL_FILE);
        System.out.println("Model saved to " + MODEL_FILE.getAbsolutePath());
    }

    private static void evaluate() throws Exception {
        DigitModel model = loadModel();
        Evaluation eval = model.evaluate();
        System.out.println(eval.stats());
        System.out.printf("Test accuracy: %.2f%%%n", eval.accuracy() * 100);
    }

    private static void predict(File imageFile) throws Exception {
        BufferedImage image = ImageIO.read(imageFile);
        if (image == null) {
            System.err.println("Cannot read image: " + imageFile);
            return;
        }
        DigitModel model = loadModel();
        float[] p = model.probabilities(image);
        int digit = model.predict(image);
        System.out.println("Predicted digit: " + digit);
        System.out.printf("Confidence: %.1f%%%n", p[digit] * 100);
    }

    private static void samples(int count) throws Exception {
        File dir = new File("samples");
        dir.mkdirs();
        MnistDataSetIterator it = new MnistDataSetIterator(count, false, 123);
        DataSet batch = it.next();
        INDArray features = batch.getFeatures();
        INDArray labels = batch.getLabels();
        for (int i = 0; i < count; i++) {
            BufferedImage img = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
            for (int j = 0; j < 784; j++) {
                int v = Math.round(features.getFloat(i, j) * 255f);
                img.getRaster().setSample(j % 28, j / 28, 0, v);
            }
            int label = labels.getRow(i).argMax(1).getInt(0);
            File out = new File(dir, "sample_" + i + "_label_" + label + ".png");
            ImageIO.write(img, "png", out);
        }
        System.out.println("Saved " + count + " images to " + dir.getAbsolutePath());
    }

    private static DigitModel loadModel() throws Exception {
        if (!MODEL_FILE.exists()) {
            System.err.println("Model not found. Run: gradlew run --args=\"train\" first.");
            System.exit(1);
        }
        return DigitModel.load(MODEL_FILE);
    }

    private static void usage() {
        System.out.println("""
                Usage:
                  train [epochs]     train on MNIST, report accuracy, save model (default 3 epochs)
                  evaluate           accuracy of the saved model on the MNIST test set
                  predict <image>    recognize the digit in an image file
                  samples [count]    export MNIST test images to ./samples""");
    }
}
