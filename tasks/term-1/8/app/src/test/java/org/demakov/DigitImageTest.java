package org.demakov;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DigitImageTest {
    @TempDir
    Path directory;

    @Test
    void centersStrokeAndKeepsProportions() {
        float[] pixels = DigitImage.prepare(stroke(Color.BLACK, Color.WHITE));
        assertEquals(28 * 28, pixels.length);
        int count = 0;
        double x = 0, y = 0;
        for (int i = 0; i < pixels.length; i++) {
            assertTrue(pixels[i] >= 0 && pixels[i] <= 1);
            if (pixels[i] > 0) {
                count++;
                x += i % 28;
                y += i / 28;
            }
        }
        assertEquals(5 * 20, count);
        assertEquals(14, x / count, 0.5);
        assertEquals(14, y / count, 0.5);
    }

    @Test
    void handlesBothPolaritiesAndTransparency() throws IOException {
        float[] expected = DigitImage.prepare(stroke(Color.BLACK, Color.WHITE));
        assertArrayEquals(expected, DigitImage.prepare(stroke(Color.WHITE, Color.BLACK)));
        Path file = directory.resolve("цифра 1.png");
        ImageIO.write(stroke(new Color(0, true), Color.BLACK), "png", file.toFile());
        assertArrayEquals(expected, DigitImage.read(file));
    }

    @Test
    void rejectsBlankImage() {
        var blank = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        assertThrows(IllegalArgumentException.class, () -> DigitImage.prepare(blank));
    }

    @Test
    void rejectsMissingAndInvalidFiles() throws IOException {
        Path path = directory.resolve("digit.png");
        assertThrows(IOException.class, () -> DigitImage.read(path));
        Files.writeString(path, "invalid");
        assertThrows(IOException.class, () -> DigitImage.read(path));
    }

    private BufferedImage stroke(Color background, Color foreground) {
        BufferedImage image = new BufferedImage(80, 60, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, 80, 60);
        g.setColor(foreground);
        g.fillRect(5, 8, 10, 40);
        g.dispose();
        return image;
    }
}
