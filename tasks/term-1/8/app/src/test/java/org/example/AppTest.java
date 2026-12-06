package org.example;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class AppTest {
    @Test
    void normalizesBothForegroundPolarities() throws IOException {
        float[] darkDigit = DigitImage.prepare(bar(Color.WHITE, Color.BLACK));
        float[] lightDigit = DigitImage.prepare(bar(Color.BLACK, Color.WHITE));
        assertArrayEquals(lightDigit, darkDigit);
        assertEquals(28 * 28, darkDigit.length);
        assertEquals(0.0f, darkDigit[0]);
        assertEquals(1.0f, darkDigit[14 * 28 + 14]);
        assertTrue(darkDigit[5 * 28 + 14] > 0);
        assertEquals(0.0f, darkDigit[3 * 28 + 14]);
    }

    @Test
    void findsLightInkOnATransparentBackground() throws IOException {
        assertArrayEquals(DigitImage.prepare(bar(Color.BLACK, Color.WHITE)), DigitImage.prepare(bar(null, Color.WHITE)));
    }

    @Test
    void preservesAOnePixelStrokeWhenShrinkingALargeImage() throws IOException {
        BufferedImage image = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.setColor(Color.BLACK);
            graphics.drawLine(113, 807, 871, 194);
        } finally {
            graphics.dispose();
        }

        float[] pixels = DigitImage.prepare(image);
        int columnsWithInk = 0;
        for (int x = 0; x < DigitImage.IMAGE_SIZE; x++) {
            for (int y = 0; y < DigitImage.IMAGE_SIZE; y++) {
                if (pixels[y * DigitImage.IMAGE_SIZE + x] > 0.15f) {
                    columnsWithInk++;
                    break;
                }
            }
        }
        assertTrue(columnsWithInk >= 20);
    }

    @Test
    void rejectsABlankImage() {
        BufferedImage blank = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
        assertThrows(IOException.class, () -> DigitImage.prepare(blank));
    }

    private static BufferedImage bar(Color background, Color foreground) {
        BufferedImage image = new BufferedImage(80, 110, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            if (background != null) {
                graphics.setColor(background);
                graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            }
            graphics.setColor(foreground);
            graphics.fillRect(11, 14, 14, 70);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
