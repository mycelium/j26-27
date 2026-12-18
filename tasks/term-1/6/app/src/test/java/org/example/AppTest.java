package org.example;

import org.classifier.Knn;
import org.classifier.Point;
import org.junit.Test;
import static org.junit.Assert.*;

public class AppTest {

    @Test
    public void classifyPoints() {
        Point[] points = {
                new Point(0, 0), new Point(1, 0),
                new Point(9, 0), new Point(10, 0),
                new Point(0, 9), new Point(0, 10)
        };
        String[] labels = {"A", "A", "B", "B", "C", "C"};

        Knn knn = new Knn(points, labels);
        assertEquals("A", knn.classify(new Point(0.1, 0.1), 3));
        assertEquals("B", knn.classify(new Point(9.5, 0.1), 3));
        assertEquals("C", knn.classify(new Point(0.1, 9.5), 3));
        assertEquals("A", knn.classify(new Point(5, 0), 2));
        assertEquals("B", knn.classify(new Point(5.1, 0), 2));
    }

    @Test(expected = IllegalArgumentException.class)
    public void wrongK() {
        Knn knn = new Knn(new Point[]{new Point(0, 0)}, new String[]{"A"});
        knn.classify(new Point(1, 1), 0);
    }
}
