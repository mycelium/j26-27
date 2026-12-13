package org.example;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.nio.file.Path;

final class DigitImage {
    static final int SIZE = 28;
    private static final int DIGIT_SIZE = 20;
    private static final int INK_THRESHOLD = 24;

    static float[] read(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IOException("Cannot read image: " + path);
        }
        return prepare(image);
    }

    static float[] prepare(BufferedImage image) throws IOException {
        int width = image.getWidth();
        int height = image.getHeight();
        boolean lightBackground = hasLightBackground(image);
        BufferedImage ink = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster raster = ink.getRaster();
        int left = width, top = height, right = -1, bottom = -1;
        int brightestInk = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = image.getRGB(x, y);
                int gray = luminance(pixel);
                int opacity = pixel >>> 24;
                int intensity = (lightBackground ? 255 - gray : gray) * opacity / 255;
                raster.setSample(x, y, 0, intensity);
                if (intensity >= INK_THRESHOLD) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                    brightestInk = Math.max(brightestInk, intensity);
                }
            }
        }
        if (right < 0) {
            throw new IOException("The image contains no visible digit.");
        }
        int cropWidth = right - left + 1;
        int cropHeight = bottom - top + 1;
        double scale = (double) DIGIT_SIZE / Math.max(cropWidth, cropHeight);
        int scaledWidth = Math.max(1, (int) Math.round(cropWidth * scale));
        int scaledHeight = Math.max(1, (int) Math.round(cropHeight * scale));
        int offsetX = (SIZE - scaledWidth) / 2;
        int offsetY = (SIZE - scaledHeight) / 2;

        float[] pixels = new float[SIZE * SIZE];
        double stepX = (double) cropWidth / scaledWidth;
        double stepY = (double) cropHeight / scaledHeight;
        for (int y = 0; y < scaledHeight; y++) {
            double y0 = top + y * stepY;
            double y1 = Math.min(bottom + 1, top + (y + 1) * stepY);
            for (int x = 0; x < scaledWidth; x++) {
                double x0 = left + x * stepX;
                double x1 = Math.min(right + 1, left + (x + 1) * stepX);
                double average = areaAverage(raster, x0, y0, x1, y1);
                pixels[(y + offsetY) * SIZE + x + offsetX] = (float) (average / brightestInk);
            }
        }
        return pixels;
    }

    // Учитываем площадь вклада каждого пикселя, чтобы сохранить тонкие штрихи при уменьшении.
    private static double areaAverage(WritableRaster raster, double x0, double y0, double x1, double y1) {
        double sum = 0;
        for (int y = (int) y0; y < y1; y++) {
            double weightY = Math.min(y + 1, y1) - Math.max(y, y0);
            for (int x = (int) x0; x < x1; x++) {
                double weightX = Math.min(x + 1, x1) - Math.max(x, x0);
                sum += raster.getSample(x, y, 0) * weightX * weightY;
            }
        }
        return sum / ((y1 - y0) * (x1 - x0));
    }

    private static boolean hasLightBackground(BufferedImage image) {
        long borderLight = 0, borderOpacity = 0, borderPixels = 0;
        long totalLight = 0, totalOpacity = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int opacity = pixel >>> 24;
                int light = luminance(pixel) * opacity;
                totalOpacity += opacity;
                totalLight += light;
                if (x == 0 || y == 0 || x == image.getWidth() - 1 || y == image.getHeight() - 1) {
                    borderOpacity += opacity;
                    borderLight += light;
                    borderPixels++;
                }
            }
        }
        if (borderOpacity < borderPixels * 128) {
            return totalLight < totalOpacity * 128;
        }
        return borderLight >= borderOpacity * 128;
    }

    private static int luminance(int pixel) {
        int red = (pixel >>> 16) & 255;
        int green = (pixel >>> 8) & 255;
        int blue = pixel & 255;
        return (299 * red + 587 * green + 114 * blue) / 1000;
    }
}
