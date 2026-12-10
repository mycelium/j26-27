package knn;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class KnnClassifier {
    private record Neighbor(int classId, double distance) { }

    private final int k;
    private final DistanceMetric metric;
    private final LabeledPoint[] trainingData;

    public KnnClassifier(LabeledPoint[] trainingData, int k, DistanceMetric metric) {
        if (trainingData == null || trainingData.length == 0) {
            throw new IllegalArgumentException("Training data must not be empty.");
        }
        if (k <= 0 || k > trainingData.length) {
            throw new IllegalArgumentException("k must be between 1 and the training size.");
        }

        this.metric = Objects.requireNonNull(metric, "Distance metric must not be null.");
        this.trainingData = Arrays.copyOf(trainingData, trainingData.length);
        if (Arrays.stream(this.trainingData).anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Training data must not contain null points.");
        }
        this.k = k;
    }

    public int predict(Point point) {
        Objects.requireNonNull(point, "Point must not be null.");

        Neighbor[] neighbors = new Neighbor[trainingData.length];
        for (int i = 0; i < trainingData.length; i++) {
            LabeledPoint trainingPoint = trainingData[i];
            neighbors[i] = new Neighbor(
                    trainingPoint.getClassId(),
                    point.distanceTo(trainingPoint.getPoint(), metric)
            );
        }

        Arrays.sort(neighbors, Comparator.comparingDouble(Neighbor::distance));
        Map<Integer, Integer> votes = new HashMap<>();
        for (int i = 0; i < k; i++) {
            votes.merge(neighbors[i].classId(), 1, Integer::sum);
        }

        int predictedClass = Integer.MAX_VALUE;
        int maxVotes = 0;
        for (Map.Entry<Integer, Integer> vote : votes.entrySet()) {
            if (vote.getValue() > maxVotes
                    || (vote.getValue() == maxVotes && vote.getKey() < predictedClass)) {
                predictedClass = vote.getKey();
                maxVotes = vote.getValue();
            }
        }
        return predictedClass;
    }
}
