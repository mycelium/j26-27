package org.example;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;


public final class DigitClassifier {

    public record Prediction(int digit, double confidence, double[] probabilities) {
    }

    private final MultiLayerNetwork net;

    private DigitClassifier(MultiLayerNetwork net) {
        this.net = net;
    }

    public static DigitClassifier load(Path modelPath) throws IOException {
        if (!Files.exists(modelPath)) {
            throw new IOException("Модель не найдена: " + modelPath.toAbsolutePath()
                    + ". Сначала выполните обучение: train");
        }
        return new DigitClassifier(ModelSerializer.restoreMultiLayerNetwork(modelPath.toFile()));
    }

    public Prediction predict(File imageFile) throws IOException {
        BufferedImage image = ImageIO.read(imageFile);
        if (image == null) {
            throw new IOException("Не удалось прочитать изображение: " + imageFile);
        }
        return predict(image);
    }

    public Prediction predict(BufferedImage image) {
        float[] pixels = DigitPreprocessor.process(image);
        INDArray input = Nd4j.create(new float[][]{pixels});
        double[] probs = net.output(input).toDoubleVector();

        int best = 0;
        for (int i = 1; i < probs.length; i++) {
            if (probs[i] > probs[best]) {
                best = i;
            }
        }
        return new Prediction(best, probs[best], probs);
    }
}
