
package org.example;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class ImagePredictor {

    public static void predict(MultiLayerNetwork model, String imagePath)
            throws IOException {

        BufferedImage original = ImageIO.read(new File(imagePath));

        if (original == null) {
            throw new IOException("Cannot read image: " + imagePath);
        }

        BufferedImage resized =
                new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);

        Graphics2D graphics = resized.createGraphics();
        graphics.drawImage(original, 0, 0, 28, 28, null);
        graphics.dispose();

        INDArray input = Nd4j.zeros(1, 784);

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {

                int gray = resized.getRaster().getSample(x, y, 0);

                double pixel = (255.0 - gray) / 255.0;

                input.putScalar(new int[]{0, y * 28 + x}, pixel);
            }
        }

        INDArray output = model.output(input);

        int predictedDigit = output.argMax(1).getInt(0);

        System.out.println("Predicted digit: " + predictedDigit);
    }
}
