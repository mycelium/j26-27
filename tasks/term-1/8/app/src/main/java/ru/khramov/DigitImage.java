package ru.khramov;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

final class DigitImage {
    private DigitImage() {
    }

    static INDArray read(Path path, int size) throws IOException {
        BufferedImage source = ImageIO.read(path.toFile());
        if (source == null) {
            throw new IOException("Неподдерживаемый формат изображения: " + path);
        }

        int width = source.getWidth();
        int height = source.getHeight();
        double background = (overWhite(source.getRGB(0, 0))
                + overWhite(source.getRGB(width - 1, 0))
                + overWhite(source.getRGB(0, height - 1))
                + overWhite(source.getRGB(width - 1, height - 1))) / 4;
        boolean invert = background >= 128;

        double scale = (double) size / Math.max(width, height);
        int scaledWidth = Math.max(1, (int) Math.round(width * scale));
        int scaledHeight = Math.max(1, (int) Math.round(height * scale));
        int offsetX = (size - scaledWidth) / 2;
        int offsetY = (size - scaledHeight) / 2;

        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(offsetX, offsetY, scaledWidth, scaledHeight);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, offsetX, offsetY, scaledWidth, scaledHeight, null);
        } finally {
            graphics.dispose();
        }

        float[] pixels = new float[size * size];
        for (int y = offsetY; y < offsetY + scaledHeight; y++) {
            for (int x = offsetX; x < offsetX + scaledWidth; x++) {
                double gray = luminance(scaled.getRGB(x, y));
                pixels[y * size + x] = (float) ((invert ? 255 - gray : gray) / 255);
            }
        }
        return Nd4j.create(pixels).reshape(1, pixels.length);
    }

    private static double overWhite(int argb) {
        double alpha = (argb >>> 24) / 255.0;
        return alpha * luminance(argb) + (1 - alpha) * 255;
    }

    private static double luminance(int rgb) {
        int red = (rgb >>> 16) & 0xFF;
        int green = (rgb >>> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return 0.299 * red + 0.587 * green + 0.114 * blue;
    }
}
