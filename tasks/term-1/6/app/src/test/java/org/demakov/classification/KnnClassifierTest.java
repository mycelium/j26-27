package org.demakov.classification;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.demakov.model.LabeledPoint;
import org.demakov.model.Point;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class KnnClassifierTest {
    private static final Point ORIGIN = new Point(0, 0);

    private LabeledPoint sample(double x, String label) {
        return new LabeledPoint(new Point(x, 0), label);
    }

    @Test
    public void keepsNearestPointsRegardlessOfInputOrder() {
        var points = List.of(sample(10, "B"), sample(9, "B"), sample(1, "B"),
                sample(3, "A"), sample(2, "A"));
        assertEquals("A", new KnnClassifier(points, 3).predict(ORIGIN));
        assertEquals("A", new KnnClassifier(points.reversed(), 3).predict(ORIGIN));
        assertEquals("B", new KnnClassifier(points, 1).predict(ORIGIN));
    }

    @Test
    public void breaksVoteTieByClosestMemberOfTiedClasses() {
        var points = List.of(sample(0, "C"), sample(1, "B"), sample(2, "A"),
                sample(3, "A"), sample(4, "B"));
        assertEquals("B", new KnnClassifier(points, 5).predict(ORIGIN));
    }

    @Test
    public void breaksEqualDistancesByLabel() {
        var points = List.of(sample(-1, "B"), sample(1, "A"));
        assertEquals("A", new KnnClassifier(points, 1).predict(ORIGIN));
        assertEquals("A", new KnnClassifier(points, 2).predict(ORIGIN));
    }

    @Test
    public void rejectsInvalidKAndEmptyDataset() {
        var points = List.of(sample(1, "A"));
        assertThrows(IllegalArgumentException.class, () -> new KnnClassifier(points, 0));
        assertThrows(IllegalArgumentException.class, () -> new KnnClassifier(points, 2));
        assertThrows(IllegalArgumentException.class, () -> new KnnClassifier(List.of(), 1));
    }

    @Test
    public void matchesFullSortOnRandomDatasets() {
        Random random = new Random(42);
        for (int trial = 0; trial < 100; trial++) {
            List<LabeledPoint> points = new ArrayList<>();
            for (int index = 0; index < 20; index++) {
                Point point = new Point(random.nextInt(11) - 5, random.nextInt(11) - 5);
                points.add(new LabeledPoint(point, String.valueOf("ABC".charAt(random.nextInt(3)))));
            }
            Point query = new Point(random.nextInt(7) - 3, random.nextInt(7) - 3);
            List<String> sorted = points.stream()
                    .sorted(Comparator.comparingDouble((LabeledPoint sample) -> {
                        double dx = sample.point().x() - query.x();
                        double dy = sample.point().y() - query.y();
                        return dx * dx + dy * dy;
                    }).thenComparing(LabeledPoint::label))
                    .map(LabeledPoint::label).toList();
            for (int k = 1; k <= points.size(); k++) {
                List<String> nearest = sorted.subList(0, k);
                String expected = nearest.stream().max(Comparator.comparingInt(
                        label -> java.util.Collections.frequency(nearest, label))).orElseThrow();
                assertEquals("trial=" + trial + ", k=" + k, expected,
                        new KnnClassifier(points, k).predict(query));
            }
        }
    }
}
