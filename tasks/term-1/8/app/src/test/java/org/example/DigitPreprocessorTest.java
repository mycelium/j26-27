package org.example;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class DigitPreprocessorTest {

    private static BufferedImage blackBarOnWhite() {
        BufferedImage img = new BufferedImage(200, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 200, 300);
        g.setColor(Color.BLACK);
        g.fillRect(90, 50, 20, 200); // вертикальная «единица»
        g.dispose();
        return img;
    }

    @Test
    void producesMnistShapedVectorInRange() {
        float[] v = DigitPreprocessor.process(blackBarOnWhite());
        assertEquals(28 * 28, v.length);
        for (float f : v) {
            assertTrue(f >= 0f && f <= 1f);
        }
    }

    @Test
    void invertsLightBackgroundAndCentersDigit() {
        float[] v = DigitPreprocessor.process(blackBarOnWhite());
        assertEquals(0f, v[0], 1e-6, "угол должен быть тёмным фоном");
        assertTrue(v[14 * 28 + 13] > 0.5f || v[14 * 28 + 14] > 0.5f, "цифра по центру должна быть яркой");
    }

    @Test
    void emptyImageIsRejected() {
        BufferedImage blank = new BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB);
        assertThrows(IllegalArgumentException.class, () -> DigitPreprocessor.process(blank));
    }
}
