package org.example;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

public class AppTest {

    @Test
    public void testKNNClassification() {
        List<Point> training = new ArrayList<>();
        training.add(new Point(1.0, 1.0, "A"));
        training.add(new Point(1.2, 1.1, "A"));
        training.add(new Point(5.0, 5.0, "B"));
        training.add(new Point(5.1, 4.9, "B"));
        training.add(new Point(3.0, 3.0, "C"));
        training.add(new Point(2.9, 3.1, "C"));

        KNNClassifier knn = new KNNClassifier(training, 3);

        // Точка рядом с кластером A
        String resultA = knn.classify(new Point(1.1, 1.05));
        assertEquals("A", resultA);

        // Точка рядом с кластером B
        String resultB = knn.classify(new Point(5.05, 5.0));
        assertEquals("B", resultB);
    }

    @Test
    public void testDistance() {
        Point p1 = new Point(0, 0, "X");
        Point p2 = new Point(3, 4, "Y");
        assertEquals(5.0, p1.distanceTo(p2), 1e-9);
    }
}
