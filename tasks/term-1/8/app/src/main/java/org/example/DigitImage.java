package org.example;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class DigitImage {
  static final int SIZE = 28;
  private static final int DIGIT_SIZE = 20;
  private static final int THRESHOLD = 24;

  static float[] read(Path path) throws IOException {
    if (!Files.isRegularFile(path)) {
      throw new IOException("Изображение не найдено: " + path);
    }
    BufferedImage image = ImageIO.read(path.toFile());
    if (image == null) {
      throw new IOException("Не удалось прочитать изображение: " + path);
    }
    return prepare(image);
  }

  static float[] prepare(BufferedImage image) throws IOException {
    int width = image.getWidth();
    int height = image.getHeight();
    boolean invert = hasLightBackground(image);
    var mask = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
    int left = width;
    int right = -1;
    int top = height;
    int bottom = -1;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int pixel = image.getRGB(x, y);
        int gray = brightness(pixel);
        int intensity = (invert ? 255 - gray : gray) * (pixel >>> 24) / 255;
        if (intensity >= THRESHOLD) {
          mask.getRaster().setSample(x, y, 0, intensity);
          left = Math.min(left, x);
          right = Math.max(right, x);
          top = Math.min(top, y);
          bottom = Math.max(bottom, y);
        }
      }
    }
    if (right < 0) {
      throw new IOException("На изображении нет видимых штрихов");
    }
    return center(mask.getSubimage(left, top, right - left + 1, bottom - top + 1));
  }

  private static float[] center(BufferedImage digit) {
    double scale = (double) DIGIT_SIZE / Math.max(digit.getWidth(), digit.getHeight());
    int width = Math.max(1, (int) Math.round(digit.getWidth() * scale));
    int height = Math.max(1, (int) Math.round(digit.getHeight() * scale));
    var canvas = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_BYTE_GRAY);
    var graphics = canvas.createGraphics();
    try {
      graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      graphics.drawImage(digit, (SIZE - width) / 2, (SIZE - height) / 2, width, height, null);
    } finally {
      graphics.dispose();
    }

    float[] pixels = canvas.getRaster().getSamples(0, 0, SIZE, SIZE, 0, (float[]) null);
    for (int i = 0; i < pixels.length; i++) {
      pixels[i] /= 255f;
    }
    return pixels;
  }

  private static boolean hasLightBackground(BufferedImage image) {
    long border = 0;
    long total = 0;
    int width = image.getWidth();
    int height = image.getHeight();
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int pixel = image.getRGB(x, y);
        int contrast = (brightness(pixel) - 128) * (pixel >>> 24);
        total += contrast;
        if (x == 0 || x == width - 1 || y == 0 || y == height - 1) {
          border += contrast;
        }
      }
    }
    // При прозрачных краях цвет штрихов определяет, нужна ли инверсия
    return border == 0 ? total < 0 : border > 0;
  }

  private static int brightness(int pixel) {
    Color color = new Color(pixel);
    return (299 * color.getRed() + 587 * color.getGreen() + 114 * color.getBlue()) / 1000;
  }
}
