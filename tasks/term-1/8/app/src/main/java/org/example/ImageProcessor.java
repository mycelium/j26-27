package org.example;

import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class ImageProcessor {

    public static final int SIZE = 28;

    public static INDArray preprocess(String imagePath)
            throws IOException {

        BufferedImage image =
                ImageIO.read(new File(imagePath));

        if (image == null) {
            throw new IOException(
                    "Unsupported image format: " + imagePath);
        }

        return preprocess(image);
    }

    public static INDArray preprocess(BufferedImage image) {

        BufferedImage resized = new BufferedImage(
                SIZE, SIZE, BufferedImage.TYPE_BYTE_GRAY);

        Graphics2D graphics = resized.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, SIZE, SIZE);

        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        graphics.drawImage(image, 0, 0, SIZE, SIZE, null);
        graphics.dispose();

        double borderSum = 0;
        int borderCount = 0;

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {

                if (x == 0 || y == 0
                        || x == SIZE - 1 || y == SIZE - 1) {

                    borderSum += resized.getRaster()
                            .getSample(x, y, 0);

                    borderCount++;
                }
            }
        }

        boolean invert =
                borderSum / borderCount > 127.5;

        float[] pixels = new float[SIZE * SIZE];

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {

                int value = resized.getRaster()
                        .getSample(x, y, 0);

                if (invert) {
                    value = 255 - value;
                }

                pixels[y * SIZE + x] = value / 255.0f;
            }
        }

        return Nd4j.create(pixels).reshape(1, SIZE * SIZE);
    }
}