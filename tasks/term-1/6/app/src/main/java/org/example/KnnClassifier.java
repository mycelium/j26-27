package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class KnnClassifier {
    public record Point(double x, double y) {
        public Point {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("Point coordinates must be finite.");
            }
        }
    }

    public record LabeledPoint(Point point, String label) {
        public LabeledPoint {
            Objects.requireNonNull(point, "point");
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("Class label must be nonempty.");
            }
        }
    }

    private record Neighbor(String label, double distance) { }

    private final List<LabeledPoint> training;
    private final int k;

    public KnnClassifier(List<LabeledPoint> training, int k) {
        if (k < 1 || k > training.size()) {
            throw new IllegalArgumentException("k must be between 1 and " + training.size() + ".");
        }
        this.training = List.copyOf(training);
        this.k = k;
    }

    public String classify(Point query) {
        List<Neighbor> neighbors = new ArrayList<>(training.size());
        for (LabeledPoint candidate : training) {
            double dx = candidate.point().x() - query.x();
            double dy = candidate.point().y() - query.y();
            neighbors.add(new Neighbor(candidate.label(), Math.hypot(dx, dy)));
        }
        neighbors.sort(Comparator.comparingDouble(Neighbor::distance).thenComparing(Neighbor::label));

        // Первым добавляется класс с ближайшим представителем.
        Map<String, Integer> votes = new LinkedHashMap<>();
        for (Neighbor neighbor : neighbors.subList(0, k)) {
            votes.merge(neighbor.label(), 1, Integer::sum);
        }

        String winner = neighbors.get(0).label();
        int highest = 0;
        for (var entry : votes.entrySet()) {
            if (entry.getValue() > highest) {
                winner = entry.getKey();
                highest = entry.getValue();
            }
        }
        return winner;
    }
}
