package org.example;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void picture28x28GivesSamePixels() {
        // black picture with one white pixel, like MNIST
        BufferedImage img = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        img.getRaster().setSample(5, 3, 0, 255);
        float[] pixels = App.toPixels(img);
        assertEquals(784, pixels.length);
        assertEquals(1.0f, pixels[3 * 28 + 5], 0.01f);
        assertEquals(0.0f, pixels[0], 0.01f);
    }

    @Test
    void whitePaperIsInverted() {
        // black digit on white paper -> must become white digit on black
        BufferedImage img = new BufferedImage(280, 280, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 280, 280);
        g.setColor(Color.BLACK);
        g.fillRect(130, 40, 20, 200); // a "1"
        g.dispose();

        float[] pixels = App.toPixels(img);
        assertTrue(pixels[0] < 0.1f);              // corner: background is dark now
        assertTrue(pixels[14 * 28 + 14] > 0.5f);   // middle: the line is bright now
    }
}
