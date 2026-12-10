package org.example;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

final class DigitImageLoader {
    private static final int IMAGE_SIZE = 28;
    private static final int DIGIT_SIZE = 20;

    private DigitImageLoader() { }

    static double[] readPixels(Path path) throws IOException {
        BufferedImage source = ImageIO.read(path.toFile());
        if (source == null) {
            throw new IOException("Unsupported image: " + path);
        }

        BufferedImage scaled = new BufferedImage(IMAGE_SIZE, IMAGE_SIZE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = scaled.createGraphics();
        int background = backgroundBrightness(source);
        graphics.setColor(new Color(background, background, background));
        graphics.fillRect(0, 0, IMAGE_SIZE, IMAGE_SIZE);
        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        double scale = Math.min(
                (double) DIGIT_SIZE / source.getWidth(),
                (double) DIGIT_SIZE / source.getHeight()
        );
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        int x = (IMAGE_SIZE - width) / 2;
        int y = (IMAGE_SIZE - height) / 2;
        graphics.drawImage(source, x, y, width, height, null);
        graphics.dispose();

        boolean invert = background >= 128;
        double[] pixels = new double[IMAGE_SIZE * IMAGE_SIZE];
        for (int row = 0; row < IMAGE_SIZE; row++) {
            for (int column = 0; column < IMAGE_SIZE; column++) {
                int gray = scaled.getRaster().getSample(column, row, 0);
                pixels[row * IMAGE_SIZE + column] = (invert ? 255 - gray : gray) / 255.0;
            }
        }
        return pixels;
    }

    private static int backgroundBrightness(BufferedImage image) {
        int maxX = image.getWidth() - 1;
        int maxY = image.getHeight() - 1;
        return (brightness(image.getRGB(0, 0))
                + brightness(image.getRGB(maxX, 0))
                + brightness(image.getRGB(0, maxY))
                + brightness(image.getRGB(maxX, maxY))) / 4;
    }

    private static int brightness(int rgb) {
        int red = (rgb >> 16) & 0xff;
        int green = (rgb >> 8) & 0xff;
        int blue = rgb & 0xff;
        return (red + green + blue) / 3;
    }
}
