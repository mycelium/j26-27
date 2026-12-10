package org.example;

import java.util.List;
import org.example.KnnClassifier.LabeledPoint;
import org.example.KnnClassifier.Point;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class AppTest {
    @Test
    public void votesAmongOnlyTheNearestNeighbors() {
        var points = List.of(sample(1, "A"), sample(2, "B"), sample(3, "B"), sample(9, "C"));
        assertEquals("B", new KnnClassifier(points, 3).classify(new Point(0, 0)));
    }

    @Test
    public void breaksVoteTiesByDistanceThenLabel() {
        var points = List.of(sample(-2, "A"), sample(1, "B"));
        assertEquals("B", new KnnClassifier(points, 2).classify(new Point(0, 0)));
        points = List.of(sample(-1, "B"), sample(1, "A"));
        assertEquals("A", new KnnClassifier(points, 2).classify(new Point(0, 0)));
    }

    @Test
    public void rejectsKOutsideTheTrainingSet() {
        var points = List.of(sample(1, "A"));
        assertThrows(IllegalArgumentException.class, () -> new KnnClassifier(points, 0));
        assertThrows(IllegalArgumentException.class, () -> new KnnClassifier(points, 2));
    }

    private static LabeledPoint sample(double x, String label) {
        return new LabeledPoint(new Point(x, 0), label);
    }
}
