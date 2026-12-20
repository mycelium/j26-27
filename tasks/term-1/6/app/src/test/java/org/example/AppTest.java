package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
  private final List<Point> points = List.of(
          new Point(4, 0, "B"),
          new Point(0, 1, "C"),
          new Point(1, 1, "A"),
          new Point(0, 3, "B"),
          new Point(2, 0, "A"));

  @Test
  void votesOnlyAmongNearestNeighbors() {
    var prediction = KnnClassifier.classify(points, 0, 0, 3);

    assertEquals(new Point(0, 0, "A"), prediction.point());
    assertEquals(List.of(points.get(1), points.get(2), points.get(4)), prediction.neighbors());
    assertEquals("C", KnnClassifier.classify(points, 0, 0, 1).point().label());
  }

  @Test
  void breaksTiesByDistanceAmongWinningClasses() {
    // У A и B по два голоса, у ближайшей точки C только один
    assertEquals("A", KnnClassifier.classify(points, 0, 0, 5).point().label());
  }

  @Test
  void rejectsInvalidInput() {
    assertThrows(IllegalArgumentException.class, () -> KnnClassifier.classify(points, 0, 0, 0));
    assertThrows(IllegalArgumentException.class, () -> KnnClassifier.classify(points, 0, 0, 6));
    assertThrows(IllegalArgumentException.class, () -> KnnClassifier.classify(points, Double.NaN, 0, 3));
  }

  @Test
  void generatesReproducibleDataAndSavesPlot(@TempDir Path directory) throws IOException {
    var data = App.generatePoints();
    assertEquals(data, App.generatePoints());
    assertEquals(30, data.size());
    for (String label : List.of("A", "B", "C")) {
      assertEquals(10, data.stream().filter(point -> point.label().equals(label)).count());
    }

    Path output = directory.resolve("knn.png");
    Plot.save(data, KnnClassifier.classify(data, 5, 4, 3), output);
    assertNotNull(ImageIO.read(output.toFile()));
  }
}
