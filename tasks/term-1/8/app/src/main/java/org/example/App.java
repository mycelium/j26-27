package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.nd4j.linalg.dataset.DataSet;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class App {

    static final Path MODEL_PATH = Paths.get("models", "mnist-cnn.zip");

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            usage();
            return;
        }
        switch (args[0]) {
            case "train" -> {
                int epochs = args.length > 1 ? Integer.parseInt(args[1]) : 5;
                int batch = args.length > 2 ? Integer.parseInt(args[2]) : 64;
                Trainer.train(epochs, batch, MODEL_PATH);
            }
            case "predict" -> {
                if (args.length < 2) {
                    usage();
                    return;
                }
                DigitClassifier classifier = DigitClassifier.load(MODEL_PATH);
                DigitClassifier.Prediction p = classifier.predict(new File(args[1]));
                System.out.printf("Цифра: %d (уверенность %.1f%%)%n", p.digit(), p.confidence() * 100);
            }
            case "samples" -> {
                int count = args.length > 1 ? Integer.parseInt(args[1]) : 10;
                exportSamples(count, Paths.get("samples"));
            }
            default -> usage();
        }
    }

    static void exportSamples(int count, Path dir) throws Exception {
        Files.createDirectories(dir);
        DataSet batch = new MnistDataSetIterator(count, false, 42).next();
        int scale = 4;
        for (int i = 0; i < count; i++) {
            float[] px = batch.getFeatures().getRow(i).toFloatVector();
            double[] label = batch.getLabels().getRow(i).toDoubleVector();
            int digit = 0;
            for (int k = 1; k < label.length; k++) {
                if (label[k] > label[digit]) {
                    digit = k;
                }
            }
            int n = DigitPreprocessor.SIZE;
            BufferedImage img = new BufferedImage(n * scale, n * scale, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < n * scale; y++) {
                for (int x = 0; x < n * scale; x++) {
                    int v = 255 - Math.round(px[(y / scale) * n + (x / scale)] * 255);
                    img.setRGB(x, y, (v << 16) | (v << 8) | v);
                }
            }
            File out = dir.resolve(String.format("sample_%02d_label_%d.png", i, digit)).toFile();
            ImageIO.write(img, "png", out);
        }
        System.out.println("Сохранено " + count + " изображений в " + dir.toAbsolutePath());
    }

    private static void usage() {
        System.out.println("""
                Использование:
                  train [эпохи=5] [batch=64]   обучить модель и измерить точность
                  predict <файл.png>           распознать цифру на изображении
                  samples [количество=10]      выгрузить примеры картинок из MNIST в samples/""");
    }
}
