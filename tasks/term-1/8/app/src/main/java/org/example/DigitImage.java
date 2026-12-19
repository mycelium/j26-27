package org.example;

import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

class DigitImage {
    static INDArray read(File file) throws IOException {
        BufferedImage source = ImageIO.read(file);
        if (source == null) {
            throw new IOException("Unsupported image format: " + file);
        }

        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = gray.createGraphics();
        graphics.drawImage(source, 0, 0, Color.WHITE, null);
        graphics.dispose();

        var pixels = gray.getRaster();
        boolean lightBackground = pixels.getSample(0, 0, 0) > 127;
        int left = width;
        int right = -1;
        int top = height;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int value = pixels.getSample(x, y, 0);
                if (lightBackground) {
                    value = 255 - value;
                    pixels.setSample(x, y, 0, value);
                }
                if (value > 50) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left) {
            throw new IOException("The image is empty");
        }

        if (width != 28 || height != 28) {
            gray = center(gray.getSubimage(left, top, right - left + 1, bottom - top + 1));
        }
        float[] values = gray.getRaster().getPixels(0, 0, 28, 28, new float[784]);
        return Nd4j.create(values).divi(255).reshape(1, 1, 28, 28);
    }

    private static BufferedImage center(BufferedImage digit) {
        double scale = 20.0 / Math.max(digit.getWidth(), digit.getHeight());
        int width = Math.max(1, (int) Math.round(digit.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(digit.getHeight() * scale));

        BufferedImage result = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(digit, (28 - width) / 2, (28 - height) / 2, width, height, null);
        graphics.dispose();
        double mass = 0;
        double sumX = 0;
        double sumY = 0;
        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int value = result.getRaster().getSample(x, y, 0);
                mass += value;
                sumX += x * value;
                sumY += y * value;
            }
        }
        int shiftX = (int) Math.round(13.5 - sumX / mass);
        int shiftY = (int) Math.round(13.5 - sumY / mass);
        BufferedImage centered = new BufferedImage(28, 28, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D canvas = centered.createGraphics();
        canvas.drawImage(result, shiftX, shiftY, null);
        canvas.dispose();
        return centered;
    }
}
