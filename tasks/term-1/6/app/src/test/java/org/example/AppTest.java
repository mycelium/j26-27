package org.example;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class AppTest {

    @Test
    public void testDistance() {
        assertEquals(5.0, App.distance(0, 0, 3, 4), 0.0001);
    }

    @Test
    public void testClassify() {
        List<App.Point> points = new ArrayList<>();
        points.add(new App.Point(0, 0, "A"));
        points.add(new App.Point(1, 0, "A"));
        points.add(new App.Point(0, 1, "A"));
        points.add(new App.Point(9, 9, "B"));
        points.add(new App.Point(9, 8, "B"));
        points.add(new App.Point(8, 9, "B"));

        assertEquals("A", App.classify(points, new App.Point(1, 1, null), 3));
        assertEquals("B", App.classify(points, new App.Point(8, 8, null), 3));
    }

    @Test
    public void testMajority() {
        // closest is B, but 2 of 3 are A
        List<App.Point> points = new ArrayList<>();
        points.add(new App.Point(1, 0, "B"));
        points.add(new App.Point(2, 0, "A"));
        points.add(new App.Point(3, 0, "A"));
        assertEquals("A", App.classify(points, new App.Point(0, 0, null), 3));
    }

    @Test
    public void testTie() {
        // 1 vote each, B is closer
        List<App.Point> points = new ArrayList<>();
        points.add(new App.Point(2, 0, "A"));
        points.add(new App.Point(1, 0, "B"));
        assertEquals("B", App.classify(points, new App.Point(0, 0, null), 2));
    }
}
