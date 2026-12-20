package org.demakov;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

public class DigitImage {
    static final int SIZE = 28;
    private static final int DIGIT_SIZE = 20;
    private static final int MIN_CONTRAST = 24;

    static float[] read(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Файл не найден: " + path);
        }
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new IOException("Не удалось прочитать изображение: " + path);
        }
        return prepare(image);
    }

    static float[] prepare(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int background = borderBrightness(image);
        BufferedImage mask = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int left = width, right = -1;
        int top = height, bottom = -1;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = image.getRGB(x, y);
                int alpha = pixel >>> 24;
                int contrast = background < 0 ? alpha
                        : Math.abs(brightness(pixel) - background) * alpha / 255;
                if (contrast >= MIN_CONTRAST) {
                    mask.setRGB(x, y, contrast * 0x010101);
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left) {
            throw new IllegalArgumentException("На изображении нет контрастной цифры.");
        }

        BufferedImage digit = mask.getSubimage(left, top, right - left + 1, bottom - top + 1);
        return center(resize(digit));
    }

    // Для прозрачного фона силу штриха задаёт альфа-канал.
    private static int borderBrightness(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        long sum = 0;
        int count = 0;
        for (int y = 0; y < height; y++) {
            // Во внутренних строках нужны только первый и последний пиксели.
            int step = y == 0 || y == height - 1 ? 1 : Math.max(1, width - 1);
            for (int x = 0; x < width; x += step) {
                int pixel = image.getRGB(x, y);
                if ((pixel >>> 24) >= 128) {
                    sum += brightness(pixel);
                    count++;
                }
            }
        }
        return count == 0 ? -1 : (int) (sum / count);
    }

    private static int brightness(int rgb) {
        int red = (rgb >>> 16) & 255;
        int green = (rgb >>> 8) & 255;
        int blue = rgb & 255;
        return (299 * red + 587 * green + 114 * blue) / 1000;
    }

    private static BufferedImage resize(BufferedImage digit) {
        double scale = (double) DIGIT_SIZE / Math.max(digit.getWidth(), digit.getHeight());
        int width = Math.max(1, (int) Math.round(digit.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(digit.getHeight() * scale));
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.drawImage(digit.getScaledInstance(width, height, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        graphics.dispose();
        return scaled;
    }

    // В MNIST центр масс штрихов находится в середине поля 28 x 28.
    private static float[] center(BufferedImage digit) {
        int mass = 0, sumX = 0, sumY = 0, max = 0;
        for (int y = 0; y < digit.getHeight(); y++) {
            for (int x = 0; x < digit.getWidth(); x++) {
                int value = digit.getRGB(x, y) & 255;
                mass += value;
                sumX += x * value;
                sumY += y * value;
                max = Math.max(max, value);
            }
        }
        if (mass == 0) {
            throw new IllegalArgumentException("Слишком тонкие штрихи.");
        }
        int dx = Math.clamp(SIZE / 2 - Math.round((float) sumX / mass), 0, SIZE - digit.getWidth());
        int dy = Math.clamp(SIZE / 2 - Math.round((float) sumY / mass), 0, SIZE - digit.getHeight());
        float[] pixels = new float[SIZE * SIZE];
        for (int y = 0; y < digit.getHeight(); y++) {
            for (int x = 0; x < digit.getWidth(); x++) {
                pixels[(y + dy) * SIZE + x + dx] = (digit.getRGB(x, y) & 255) / (float) max;
            }
        }
        return pixels;
    }
}
