package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
  @Test
  void rejectsInvalidArguments() {
    assertThrows(IllegalArgumentException.class, () -> App.run(new String[0]));
    assertThrows(IllegalArgumentException.class, () -> App.run(new String[]{"train", "0"}));
    assertThrows(IllegalArgumentException.class, () -> App.run(new String[]{"train", "1.5"}));
    assertThrows(IllegalArgumentException.class, () -> App.run(new String[]{"predict"}));
    assertThrows(IllegalArgumentException.class, () -> App.run(new String[]{"evaluate", "1"}));
  }

  @Test
  void checksImageBeforeTraining(@TempDir Path directory) {
    Path missing = directory.resolve("missing.png");
    IOException error = assertThrows(IOException.class, () -> App.run(new String[]{missing.toString()}));
    assertEquals("Изображение не найдено: " + missing, error.getMessage());
  }

  @Test
  void rejectsBlankImage() {
    var blank = new BufferedImage(28, 28, BufferedImage.TYPE_INT_RGB);
    assertThrows(IOException.class, () -> DigitImage.prepare(blank));
  }

  @Test
  void scalesAndCentersStrokeOnDifferentBackgrounds() throws IOException {
    float[] expected = new float[28 * 28];
    for (int y = 4; y < 24; y++) {
      for (int x = 12; x < 16; x++) {
        expected[y * 28 + x] = 1;
      }
    }
    assertArrayEquals(expected, stroke(Color.BLACK, Color.WHITE));
    assertArrayEquals(expected, stroke(Color.WHITE, Color.BLACK));
    assertArrayEquals(expected, stroke(new Color(0, true), Color.BLACK));
    assertArrayEquals(expected, stroke(new Color(0, true), Color.WHITE));
  }

  private static float[] stroke(Color background, Color ink) throws IOException {
    var image = new BufferedImage(50, 60, BufferedImage.TYPE_INT_ARGB);
    var graphics = image.createGraphics();
    try {
      graphics.setColor(background);
      graphics.fillRect(0, 0, 50, 60);
      graphics.setColor(ink);
      graphics.fillRect(5, 8, 8, 40);
    } finally {
      graphics.dispose();
    }
    return DigitImage.prepare(image);
  }
}
