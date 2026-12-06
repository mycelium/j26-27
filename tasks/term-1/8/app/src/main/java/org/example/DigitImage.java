package org.example;

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

final class DigitImage {
    static final int IMAGE_SIZE = 28;
    private static final int DIGIT_SIZE = 20;
    private static final int THIN_DIGIT_SIZE = 22;
    private static final double THIN_INK_FRACTION = 0.05;
    private static final float THICKENING_FACTOR = 0.65f;

    static float[] read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Image file not found: " + file);
        }
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("Cannot read the image. Use PNG or JPEG: " + file);
        }
        return prepare(image);
    }

    static float[] prepare(BufferedImage source) throws IOException {
        int width = source.getWidth();
        int height = source.getHeight();
        int[] pixels = source.getRGB(0, 0, width, height, null, 0, width);
        double background = backgroundBrightness(pixels, width, height);
        BufferedImage ink = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        WritableRaster inkRaster = ink.getRaster();
        int peak = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];
                double contrast = background >= 128 ? background - brightness(pixel) : brightness(pixel) - background;
                int intensity = (int) Math.round(Math.max(0, contrast) * (pixel >>> 24) / 255.0);
                inkRaster.setSample(x, y, 0, intensity);
                peak = Math.max(peak, intensity);
            }
        }
        if (peak < 13) {
            throw new IOException("No visible digit found in the image.");
        }

        int left = width;
        int right = 0;
        int top = height;
        int bottom = 0;
        int threshold = peak / 8;
        long inkAmount = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int intensity = inkRaster.getSample(x, y, 0);
                if (intensity >= threshold) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                    inkAmount += intensity;
                }
            }
        }

        int cropWidth = right - left + 1;
        int cropHeight = bottom - top + 1;
        double inkFraction = inkAmount / ((double) peak * cropWidth * cropHeight);
        boolean thin = inkFraction < THIN_INK_FRACTION;
        int targetSize = thin ? THIN_DIGIT_SIZE : DIGIT_SIZE;
        double scale = (double) targetSize / Math.max(cropWidth, cropHeight);
        int scaledWidth = Math.max(1, (int) Math.round(cropWidth * scale));
        int scaledHeight = Math.max(1, (int) Math.round(cropHeight * scale));
        Raster crop = inkRaster.createChild(left, top, cropWidth, cropHeight, 0, 0, null);
        float[] scaled = resizeByArea(crop, scaledWidth, scaledHeight);
        float[] centered = center(scaled, scaledWidth, scaledHeight);
        return thin ? thicken(centered) : centered;
    }

    private static float[] resizeByArea(Raster crop, int width, int height) {
        float[] result = new float[width * height];
        double stepX = (double) crop.getWidth() / width;
        double stepY = (double) crop.getHeight() / height;
        for (int y = 0; y < height; y++) {
            double top = y * stepY;
            double bottom = Math.min((y + 1) * stepY, crop.getHeight());
            int lastY = (int) Math.ceil(bottom);
            for (int x = 0; x < width; x++) {
                double left = x * stepX;
                double right = Math.min((x + 1) * stepX, crop.getWidth());
                int lastX = (int) Math.ceil(right);
                double sum = 0;
                for (int sourceY = (int) top; sourceY < lastY; sourceY++) {
                    double weightY = Math.min(sourceY + 1, bottom) - Math.max(sourceY, top);
                    for (int sourceX = (int) left; sourceX < lastX; sourceX++) {
                        double weightX = Math.min(sourceX + 1, right) - Math.max(sourceX, left);
                        sum += crop.getSample(sourceX, sourceY, 0) * weightX * weightY;
                    }
                }
                result[y * width + x] = (float) (sum / ((right - left) * (bottom - top)));
            }
        }
        return result;
    }

    private static double backgroundBrightness(int[] pixels, int width, int height) {
        double borderSum = 0;
        double borderOpacity = 0;
        double imageSum = 0;
        double imageOpacity = 0;
        int borderPixels = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];
                double opacity = (pixel >>> 24) / 255.0;
                double weightedBrightness = brightness(pixel) * opacity;
                imageSum += weightedBrightness;
                imageOpacity += opacity;
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    borderSum += weightedBrightness;
                    borderOpacity += opacity;
                    borderPixels++;
                }
            }
        }
        if (borderOpacity >= 0.5 * borderPixels) {
            return borderSum / borderOpacity;
        }
        return imageSum < 128 * imageOpacity ? 255 : 0;
    }

    private static double brightness(int pixel) {
        return (299 * ((pixel >>> 16) & 255) + 587 * ((pixel >>> 8) & 255) + 114 * (pixel & 255)) / 1000.0;
    }

    private static float[] center(float[] pixels, int width, int height) throws IOException {
        double mass = 0;
        double momentX = 0;
        double momentY = 0;
        float peak = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float intensity = pixels[y * width + x];
                mass += intensity;
                momentX += intensity * x;
                momentY += intensity * y;
                peak = Math.max(peak, intensity);
            }
        }
        if (mass == 0) {
            throw new IOException("No visible digit remained after resizing the image.");
        }
        double center = (IMAGE_SIZE - 1) / 2.0;
        int offsetX = Math.clamp((int) Math.round(center - momentX / mass), 0, IMAGE_SIZE - width);
        int offsetY = Math.clamp((int) Math.round(center - momentY / mass), 0, IMAGE_SIZE - height);
        float[] result = new float[IMAGE_SIZE * IMAGE_SIZE];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                result[(y + offsetY) * IMAGE_SIZE + x + offsetX] = pixels[y * width + x] / peak;
            }
        }
        return result;
    }

    private static float[] thicken(float[] pixels) {
        float[] result = pixels.clone();
        for (int y = 1; y < IMAGE_SIZE - 1; y++) {
            for (int x = 1; x < IMAGE_SIZE - 1; x++) {
                int index = y * IMAGE_SIZE + x;
                float horizontal = Math.max(pixels[index - 1], pixels[index + 1]);
                float vertical = Math.max(pixels[index - IMAGE_SIZE], pixels[index + IMAGE_SIZE]);
                result[index] = Math.max(pixels[index], Math.max(horizontal, vertical) * THICKENING_FACTOR);
            }
        }
        return result;
    }
}
