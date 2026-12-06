package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {

    private BufferedImage image;

    @BeforeEach
    void createImage() {
        image = new BufferedImage(14, 28, BufferedImage.TYPE_INT_RGB);
    }

    @Test
    void centersNarrowImageOnBlackBackground() {
        image.setRGB(7, 14, Color.WHITE.getRGB());

        var features = App.imageFeatures(image);

        assertArrayEquals(new long[]{1, 784}, features.shape());
        assertEquals(1.0f, features.getFloat(0, 14 * 28 + 14));
        assertEquals(0.0f, features.getFloat(0, 14 * 28));
    }

    @Test
    void invertsBlackDigitOnWhiteBackground() {
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        } finally {
            graphics.dispose();
        }
        image.setRGB(7, 14, Color.BLACK.getRGB());

        var features = App.imageFeatures(image);

        assertEquals(1.0f, features.getFloat(0, 14 * 28 + 14));
        assertEquals(0.0f, features.getFloat(0, 14 * 28));
    }
}
