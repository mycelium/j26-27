package org.example;

import java.util.*;

public class KNNClassifier {

    private final List<Point> trainingData;
    private final int k;

    public KNNClassifier(List<Point> trainingData, int k) {
        if (trainingData == null || trainingData.isEmpty()) {
            throw new IllegalArgumentException(
                    "Training data is empty"
            );
        }

        if (k <= 0 || k > trainingData.size()) {
            throw new IllegalArgumentException(
                    "Invalid value of k"
            );
        }

        for (Point point : trainingData) {
            if (point.label() == null) {
                throw new IllegalArgumentException(
                        "Training point must have a label"
                );
            }
        }

        this.trainingData = List.copyOf(trainingData);
        this.k = k;
    }

    public List<Point> findNeighbors(Point target) {
        return trainingData.stream()
                .sorted(Comparator.comparingDouble(
                        point -> point.distanceTo(target)
                ))
                .limit(k)
                .toList();
    }

    public String classify(Point target) {
        List<Point> neighbors = findNeighbors(target);

        Map<String, Integer> votes = new LinkedHashMap<>();

        for (Point neighbor : neighbors) {
            votes.merge(neighbor.label(), 1, Integer::sum);
        }

        String bestLabel = null;
        int maxVotes = 0;

        for (Map.Entry<String, Integer> entry : votes.entrySet()) {
            if (entry.getValue() > maxVotes) {
                bestLabel = entry.getKey();
                maxVotes = entry.getValue();
            }
        }

        return bestLabel;
    }
}