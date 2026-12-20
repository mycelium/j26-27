package org.example;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    private final List<Point> points = List.of(
            new Point(1, 1, "A"),
            new Point(2, 2, "A"),
            new Point(1, 2, "A"),

            new Point(8, 8, "B"),
            new Point(9, 8, "B"),
            new Point(8, 9, "B"),

            new Point(8, 1, "C"),
            new Point(9, 1, "C"),
            new Point(8, 2, "C")
    );

    @Test
    void testDistance() {
        Point a = new Point(0, 0);
        Point b = new Point(3, 4);

        assertEquals(5.0, a.distanceTo(b), 0.0001);
    }

    @Test
    void testClassA() {
        KNNClassifier classifier = new KNNClassifier(points, 3);

        assertEquals("A",
                classifier.classify(new Point(2, 1)));
    }

    @Test
    void testClassB() {
        KNNClassifier classifier = new KNNClassifier(points, 3);

        assertEquals("B",
                classifier.classify(new Point(9, 9)));
    }

    @Test
    void testClassC() {
        KNNClassifier classifier = new KNNClassifier(points, 3);

        assertEquals("C",
                classifier.classify(new Point(9, 2)));
    }

    @Test
    void testNeighborsCount() {
        KNNClassifier classifier = new KNNClassifier(points, 3);

        assertEquals(3,
                classifier.findNeighbors(new Point(2, 2)).size());
    }

    @Test
    void testInvalidK() {
        assertThrows(IllegalArgumentException.class,
                () -> new KNNClassifier(points, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new KNNClassifier(points, 100));
    }

    @Test
    void testEmptyTrainingData() {
        assertThrows(IllegalArgumentException.class,
                () -> new KNNClassifier(List.of(), 3));
    }

    @Test
    void testTie() {
        List<Point> data = List.of(
                new Point(1, 0, "A"),
                new Point(3, 0, "B")
        );

        KNNClassifier classifier = new KNNClassifier(data, 2);

        assertEquals("A",
                classifier.classify(new Point(0, 0)));
    }
}