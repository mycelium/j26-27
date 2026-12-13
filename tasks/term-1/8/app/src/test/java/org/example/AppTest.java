package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    private BufferedImage image(Color background, Color digit) {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, 28, 28);
        g.setColor(digit);
        g.fillRect(12, 5, 4, 18);
        g.dispose();
        return image;
    }

    @Test
    void whiteDigit() {
        float[] pixels = DigitImage.toPixels(image(Color.BLACK, Color.WHITE));
        assertEquals(784, pixels.length);
        assertEquals(0.0f, pixels[0]);
        assertEquals(1.0f, pixels[10 * 28 + 13]);
    }

    @Test
    void blackDigit() {
        float[] pixels = DigitImage.toPixels(image(Color.WHITE, Color.BLACK));
        assertEquals(0.0f, pixels[0]);
        assertEquals(1.0f, pixels[10 * 28 + 13]);
    }

    @Test
    void resizeImage() {
        BufferedImage large = new BufferedImage(56, 56, BufferedImage.TYPE_INT_RGB);
        assertEquals(784, DigitImage.toPixels(large).length);
    }

    @Test
    void saveAndReadImage(@TempDir File directory) throws IOException {
        float[] pixels = DigitImage.toPixels(image(Color.BLACK, Color.WHITE));
        File file = new File(directory, "digit.png");
        DigitImage.save(pixels, file);
        assertArrayEquals(pixels, DigitImage.toPixels(ImageIO.read(file)), 0.0001f);
    }

    @Test
    void networkOutput() {
        MultiLayerNetwork model = App.createModel();
        INDArray output = model.output(Nd4j.zeros(1, 784), false);
        assertArrayEquals(new long[]{1, 10}, output.shape());
        assertEquals(1.0, output.sumNumber().doubleValue(), 0.0001);
    }

    @Test
    void saveAndLoadModel(@TempDir File directory) throws IOException {
        MultiLayerNetwork model = App.createModel();
        INDArray input = Nd4j.ones(1, 784);
        INDArray expected = model.output(input, false);
        File file = new File(directory, "model.zip");
        model.save(file);
        MultiLayerNetwork restored = MultiLayerNetwork.load(file, false);
        INDArray actual = restored.output(input, false);
        for (int i = 0; i < 10; i++) {
            assertEquals(expected.getDouble(0, i), actual.getDouble(0, i), 0.0001);
        }
    }
}
