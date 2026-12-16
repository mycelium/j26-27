package spbpu.konotopov;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
    @Test
    void convertsWhiteBackgroundToZero(@TempDir File directory) throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, Color.WHITE.getRGB());
        File file = new File(directory, "digit.png");
        ImageIO.write(image, "png", file);

        var input = App.readImage(file);
        assertEquals(784, input.length());
        assertEquals(0f, input.getFloat(0, 0));
        assertEquals(1f, input.getFloat(0, 783));
    }

    @Test
    void rejectsTextFile(@TempDir File directory) throws IOException {
        File file = new File(directory, "digit.txt");
        Files.writeString(file.toPath(), "2");

        assertThrows(IOException.class, () -> App.readImage(file));
    }
}
