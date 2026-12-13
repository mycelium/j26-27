package org.example;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DigitImageTest {
    @Test
    void normalizesOpaqueAndTransparentBackgrounds() throws IOException {
        float[] darkInk = DigitImage.prepare(stroke(Color.WHITE, Color.BLACK));
        float[] lightInk = DigitImage.prepare(stroke(Color.BLACK, Color.WHITE));
        float[] transparent = DigitImage.prepare(stroke(new Color(0, 0, 0, 0), Color.BLACK));
        assertArrayEquals(darkInk, lightInk, 0.0001f);
        assertArrayEquals(darkInk, transparent, 0.0001f);
        assertEquals(28 * 28, darkInk.length);
        assertEquals(0.0f, darkInk[0]);
        assertTrue(darkInk[14 * 28 + 14] > 0.9f);
    }

    @Test
    void rejectsBlankImage() {
        var image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_ARGB);
        assertThrows(IOException.class, () -> DigitImage.prepare(image));
    }

    private static BufferedImage stroke(Color background, Color foreground) {
        var image = new BufferedImage(80, 120, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(background);
            graphics.fillRect(0, 0, 80, 120);
            graphics.setColor(foreground);
            graphics.fillRect(14, 17, 10, 78);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
