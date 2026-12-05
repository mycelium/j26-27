package org.example;

import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

class DigitImage {
    static INDArray read(Path file) throws IOException {
        BufferedImage input = ImageIO.read(file.toFile());
        if (input == null) {
            throw new IOException("Unsupported image: " + file);
        }

        int side = App.SIDE;
        var resized = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        var graphics = resized.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, side, side);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(input, 0, 0, side, side, null);
        } finally {
            graphics.dispose();
        }

        float[] pixels = new float[side * side];
        float border = 0;
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                float value = gray(resized.getRGB(x, y));
                pixels[y * side + x] = value;
                if (y == 0 || y == side - 1 || x == 0 || x == side - 1) {
                    border += value;
                }
            }
        }

        // MNIST has a light digit on a dark background
        if (border / (4 * side - 4) > 0.5f) {
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = 1 - pixels[i];
            }
        }
        return Nd4j.create(pixels).reshape(1, pixels.length);
    }

    private static float gray(int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        return (299 * r + 587 * g + 114 * b) / 255000f;
    }
}
