package org.example;

import org.junit.jupiter.api.Test;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testModelCreation() {
        MultiLayerNetwork model = DigitCNN.create();

        assertNotNull(model);
        assertEquals(6, model.getnLayers());
    }

    @Test
    void testParameterCount() {
        MultiLayerNetwork model = DigitCNN.create();

        assertEquals(27562L, model.numParams());
    }

    @Test
    void testOutputShape() {
        MultiLayerNetwork model = DigitCNN.create();

        INDArray input = Nd4j.zeros(1, 784);
        INDArray output = model.output(input, false);

        assertArrayEquals(
                new long[]{1, 10},
                output.shape()
        );
    }

    @Test
    void testProbabilitySum() {
        MultiLayerNetwork model = DigitCNN.create();

        INDArray input = Nd4j.rand(1, 784);
        INDArray output = model.output(input, false);

        assertEquals(
                1.0,
                output.sumNumber().doubleValue(),
                0.0001
        );
    }

    @Test
    void testImageShape() {
        BufferedImage image = new BufferedImage(
                280, 280, BufferedImage.TYPE_INT_RGB
        );

        INDArray result = ImageProcessor.preprocess(image);

        assertArrayEquals(
                new long[]{1, 784},
                result.shape()
        );
    }

    @Test
    void testPixelNormalization() {
        BufferedImage image = createTestImage();

        INDArray result = ImageProcessor.preprocess(image);

        assertTrue(
                result.minNumber().doubleValue() >= 0.0
        );

        assertTrue(
                result.maxNumber().doubleValue() <= 1.0
        );
    }

    @Test
    void testWhiteBackgroundInversion() {
        BufferedImage image = createTestImage();

        INDArray result = ImageProcessor.preprocess(image);

        // Белый фон должен стать черным.
        assertEquals(
                0.0,
                result.getDouble(0, 0),
                0.001
        );

        // Черная линия должна стать белой.
        assertEquals(
                1.0,
                result.getDouble(0, 14 * 28 + 14),
                0.001
        );
    }

    @Test
    void testInvalidEpochCount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ModelTrainer.train(0, "test.zip")
        );
    }

    private BufferedImage createTestImage() {
        BufferedImage image = new BufferedImage(
                280, 280, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 280, 280);

        graphics.setColor(Color.BLACK);
        graphics.fillRect(120, 40, 40, 200);

        graphics.dispose();

        return image;
    }
}