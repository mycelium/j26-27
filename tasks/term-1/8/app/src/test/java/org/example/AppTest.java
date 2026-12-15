package org.example;

import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    @Test
    void sameDigitOnDifferentBackgrounds() {
        BufferedImage dark = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        BufferedImage light = new BufferedImage(120, 60, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 60; y++) {
            for (int x = 0; x < 120; x++) {
                light.setRGB(x, y, 0xFFFFFF);
            }
        }
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 4; x++) {
                dark.setRGB(8 + x, 3 + y, 0xFFFFFF);
                light.setRGB(90 + x, 26 + y, 0);
            }
        }
        float[] data = App.pixels(dark);
        assertEquals(784, data.length);
        assertEquals(0.0f, data[0]);
        assertEquals(1.0f, data[14 * 28 + 14]);
        assertArrayEquals(data, App.pixels(light), 0.0001f);
    }

    @Test
    void emptyImage() {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        assertThrows(IllegalArgumentException.class, () -> App.pixels(image));
    }
}
