package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DigitImageLoaderTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void convertsBlackDigitOnWhiteBackgroundToMnistPixels() throws Exception {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 28, 28);
        graphics.setColor(Color.BLACK);
        graphics.fillRect(10, 4, 8, 20);
        graphics.dispose();

        Path imagePath = temporaryDirectory.resolve("digit.png");
        ImageIO.write(image, "png", imagePath.toFile());
        double[] pixels = DigitImageLoader.readPixels(imagePath);

        assertEquals(28 * 28, pixels.length);
        assertTrue(pixels[14 * 28 + 14] > 0.9);
        assertTrue(pixels[0] < 0.1);
    }

    @Test
    void keepsWhiteDigitOnBlackBackgroundInMnistFormat() throws Exception {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, 0, 28, 28);
        graphics.setColor(Color.WHITE);
        graphics.fillRect(10, 4, 8, 20);
        graphics.dispose();

        Path imagePath = temporaryDirectory.resolve("light-digit.png");
        ImageIO.write(image, "png", imagePath.toFile());
        double[] pixels = DigitImageLoader.readPixels(imagePath);

        assertEquals(28 * 28, pixels.length);
        assertTrue(pixels[14 * 28 + 14] > 0.9);
        assertTrue(pixels[0] < 0.1);
    }
}
