package org.example;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

final class KnnClassifier {
  record Prediction(Point point, List<Point> neighbors) {}

  static Prediction classify(List<Point> points, double x, double y, int k) {
    if (!Double.isFinite(x) || !Double.isFinite(y)) {
      throw new IllegalArgumentException("Координаты должны быть конечными числами");
    }
    if (k < 1 || k > points.size()) {
      throw new IllegalArgumentException("k должно быть от 1 до " + points.size());
    }

    List<Point> neighbors = points.stream()
            .sorted(Comparator.comparingDouble(point -> point.distanceTo(x, y)))
            .limit(k)
            .toList();

    Map<String, Long> votes = neighbors.stream().collect(groupingBy(Point::label, counting()));
    long maxVotes = Collections.max(votes.values());

    // При равенстве голосов выбираем ближайшего соседа среди лидирующих классов
    String label = neighbors.stream()
            .map(Point::label)
            .filter(candidate -> votes.get(candidate) == maxVotes)
            .findFirst()
            .orElseThrow();

    return new Prediction(new Point(x, y, label), neighbors);
  }
}
