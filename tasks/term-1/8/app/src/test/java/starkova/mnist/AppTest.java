package starkova.mnist;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;
import org.nd4j.linalg.factory.Nd4j;

class AppTest {
    @Test
    void normalizesBothImagePolarities() {
        var lightDigit = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        var darkDigit = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
        var graphics = darkDigit.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 28, 28);
        graphics.dispose();
        lightDigit.setRGB(14, 14, Color.WHITE.getRGB());
        darkDigit.setRGB(14, 14, Color.BLACK.getRGB());

        var pixels = App.imagePixels(lightDigit);
        assertEquals(0, pixels[0], 1e-6f);
        assertEquals(1, pixels[14 * 28 + 14], 1e-6f);
        assertArrayEquals(pixels, App.imagePixels(darkDigit), 1e-6f);
    }

    @Test
    void modelOutputsTenClassProbabilities() {
        var model = App.createModel();
        var output = model.output(Nd4j.zeros(1, 1, 28, 28), false);

        assertArrayEquals(new long[] {1, 10}, output.shape());
        assertEquals(1, output.sumNumber().doubleValue(), 1e-6);
    }
}
