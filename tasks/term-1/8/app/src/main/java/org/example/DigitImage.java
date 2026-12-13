package org.example;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class DigitImage {
    public static float[] toPixels(BufferedImage image) {
        BufferedImage resized = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resized.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 28, 28);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, 28, 28, null);
        g.dispose();

        int corners = gray(resized.getRGB(0, 0)) + gray(resized.getRGB(27, 0))
                + gray(resized.getRGB(0, 27)) + gray(resized.getRGB(27, 27));
        boolean invert = corners / 4 > 127;
        float[] pixels = new float[784];
        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int value = gray(resized.getRGB(x, y));
                if (invert) {
                    value = 255 - value;
                }
                pixels[y * 28 + x] = value / 255.0f;
            }
        }
        return pixels;
    }

    private static int gray(int rgb) {
        int red = (rgb >> 16) & 255;
        int green = (rgb >> 8) & 255;
        int blue = rgb & 255;
        return (red + green + blue) / 3;
    }

    public static void save(float[] pixels, File file) throws IOException {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int value = Math.round(pixels[y * 28 + x] * 255);
                image.setRGB(x, y, new Color(value, value, value).getRGB());
            }
        }
        ImageIO.write(image, "png", file);
    }
}
