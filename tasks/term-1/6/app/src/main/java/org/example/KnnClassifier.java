package org.example;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KnnClassifier {
    private final List<LabeledPoint> trainingData;
    private final int k;

    public KnnClassifier(List<LabeledPoint> trainingData, int k) {
        if (trainingData == null || trainingData.isEmpty()) {
            throw new IllegalArgumentException("Training data cannot be empty.");
        }
        if (k <= 0 || k > trainingData.size()) {
            throw new IllegalArgumentException("k must be between 1 and " + trainingData.size());
        }
        this.trainingData = List.copyOf(trainingData);
        this.k = k;
    }

    public List<LabeledPoint> findNearestNeighbors(Point target) {
        return trainingData.stream()
                .sorted(Comparator.comparingDouble(lp -> lp.point().distanceTo(target)))
                .limit(k)
                .toList();
    }

    public String classify(Point target) {
        List<LabeledPoint> neighbors = findNearestNeighbors(target);

        Map<String, Integer> counts = new HashMap<>();
        Map<String, Double> distanceSums = new HashMap<>();

        for (LabeledPoint neighbor : neighbors) {
            String label = neighbor.label();
            double dist = neighbor.point().distanceTo(target);
            counts.merge(label, 1, Integer::sum);
            distanceSums.merge(label, dist, Double::sum);
        }

        return counts.entrySet().stream()
                .max(Comparator
                        .comparingInt((Map.Entry<String, Integer> e) -> e.getValue())
                        .thenComparingDouble(e -> -distanceSums.get(e.getKey())))
                .map(Map.Entry::getKey)
                .orElseThrow();
    }

    public int getK() {
        return k;
    }

    public List<LabeledPoint> getTrainingData() {
        return trainingData;
    }
}