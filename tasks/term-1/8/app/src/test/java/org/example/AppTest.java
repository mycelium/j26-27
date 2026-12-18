package org.example;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testImagePixels() {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        image.getRaster().setSample(10, 5, 0, 255);

        float[] pixels = App.imagePixels(image, false);

        assertEquals(784, pixels.length);
        assertEquals(1.0f, pixels[5 * 28 + 10], 0.0001f);
        assertEquals(0.0f, pixels[0], 0.0001f);
    }

    @Test
    void testInvertColors() {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        image.getRaster().setSample(0, 0, 0, 255);

        float[] pixels = App.imagePixels(image, true);

        assertEquals(0.0f, pixels[0], 0.0001f);
        assertEquals(1.0f, pixels[1], 0.0001f);
    }
}
