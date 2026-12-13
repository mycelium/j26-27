package org.example;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class AppTest {
    @Test
    public void distanceTest() {
        Point p1 = new Point(0, 0, "A");
        Point p2 = new Point(3, 4, "B");
        assertEquals(5.0, App.distance(p1, p2), 0.0001);
    }

    @Test
    public void classATest() {
        assertEquals("A", App.classify(App.createPoints(), new Point(2.5, 2, null), 3));
    }

    @Test
    public void classBTest() {
        assertEquals("B", App.classify(App.createPoints(), new Point(8, 2.5, null), 3));
    }

    @Test
    public void classCTest() {
        assertEquals("C", App.classify(App.createPoints(), new Point(5, 8.5, null), 3));
    }

    @Test
    public void tieTest() {
        Point[] points = {new Point(1, 0, "A"), new Point(3, 0, "B"), new Point(2, 0, "C")};
        assertEquals("A", App.classify(points, new Point(0, 0, null), 3));
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidKTest() {
        App.classify(App.createPoints(), new Point(0, 0, null), 0);
    }
}
