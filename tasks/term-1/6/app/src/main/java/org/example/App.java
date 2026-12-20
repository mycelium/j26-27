package org.example;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class App {
  private static final int K = 3;
  private static final int POINTS_PER_CLASS = 10;

  public static void main(String[] args) {
    if (args.length != 2) {
      System.err.println("Укажи две координаты точки: x y");
      System.exit(1);
    }

    try {
      double x = Double.parseDouble(args[0]);
      double y = Double.parseDouble(args[1]);

      List<Point> points = generatePoints();
      var prediction = KnnClassifier.classify(points, x, y, K);
      System.out.printf("Точка (%s, %s), k = %d, класс %s%n", x, y, K, prediction.point().label());

      Path output = Path.of("knn.png");
      Plot.save(points, prediction, output);
      System.out.println("График сохранён в " + output.toAbsolutePath());
    } catch (NumberFormatException exception) {
      System.err.println("Координаты должны быть числами");
      System.exit(1);
    } catch (IllegalArgumentException exception) {
      System.err.println(exception.getMessage());
      System.exit(1);
    } catch (IOException exception) {
      System.err.println("Не удалось сохранить график: " + exception.getMessage());
      System.exit(1);
    }
  }

  static List<Point> generatePoints() {
    var random = new Random(42);
    var points = new ArrayList<Point>();
    for (int i = 0; i < POINTS_PER_CLASS; i++) {
      points.add(new Point(random.nextGaussian(2, 1), random.nextGaussian(2, 1), "A"));
      points.add(new Point(random.nextGaussian(8, 1), random.nextGaussian(2, 1), "B"));
      points.add(new Point(random.nextGaussian(5, 1), random.nextGaussian(8, 1), "C"));
    }
    return points;
  }
}
