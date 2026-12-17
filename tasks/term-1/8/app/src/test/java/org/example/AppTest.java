package org.example;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    private static BufferedImage image(Color background, Color foreground) {
        BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, 100, 100);
        g.setColor(foreground);
        g.fillRect(45, 15, 10, 70);
        g.dispose();
        return img;
    }

    @Test
    void preprocessingProducesMnistFormat() {
        float[] pixels = DigitModel.ImagePreprocessor.toPixels(image(Color.BLACK, Color.WHITE));
        assertEquals(784, pixels.length);
        for (float p : pixels) {
            assertTrue(p >= 0f && p <= 1f);
        }
    }

    @Test
    void darkDigitOnLightBackgroundIsInverted() {
        float[] pixels = DigitModel.ImagePreprocessor.toPixels(image(Color.WHITE, Color.BLACK));
        float mean = 0;
        for (float p : pixels) {
            mean += p;
        }
        assertTrue(mean / pixels.length < 0.5f, "background should become dark");
    }

    @Test
    void untrainedModelReturnsProbabilityDistribution() {
        DigitModel model = DigitModel.build();
        float[] p = model.probabilities(image(Color.BLACK, Color.WHITE));
        assertEquals(10, p.length);
        float sum = 0;
        for (float v : p) {
            sum += v;
        }
        assertEquals(1f, sum, 1e-3f);
        assertTrue(model.predict(image(Color.BLACK, Color.WHITE)) >= 0);
    }
}
