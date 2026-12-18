package org.classifier;

import java.util.HashMap;
import java.util.Map;

public class Knn {

    private final Point[] points;
    private final String[] labels;

    public Knn(Point[] points, String[] labels) {
        if (points.length == 0 || points.length != labels.length) {
            throw new IllegalArgumentException("Each point must have a class label");
        }

        this.points = points;
        this.labels = labels;
    }

    public String classify(Point point, int k) {
        if (k < 1 || k > points.length) {
            throw new IllegalArgumentException("Wrong number of neighbors");
        }

        double[] distances = new double[points.length];

        for (int i = 0; i < points.length; i++) {
            double dx = point.x() - points[i].x();
            double dy = point.y() - points[i].y();
            distances[i] = Math.sqrt(dx * dx + dy * dy);
        }

        boolean[] used = new boolean[points.length];
        String[] neighbors = new String[k];
        Map<String, Integer> votes = new HashMap<>();

        // Find the k nearest points one by one.
        for (int i = 0; i < k; i++) {
            int nearest = -1;

            for (int j = 0; j < points.length; j++) {
                if (!used[j] && (nearest == -1 || distances[j] < distances[nearest])) {
                    nearest = j;
                }
            }

            used[nearest] = true;
            String label = labels[nearest];
            neighbors[i] = label;
            votes.put(label, votes.getOrDefault(label, 0) + 1);
        }

        // If votes are equal, choose the class of the nearest neighbor
        // among the classes with the most votes.
        String result = neighbors[0];
        for (String label : neighbors) {
            if (votes.get(label) > votes.get(result)) {
                result = label;
            }
        }

        return result;
    }
}
