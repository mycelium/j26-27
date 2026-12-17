package org.example;

import org.junit.Test;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class AppTest {
    @Test
    public void classifiesPointsInAllThreeGroups() {
        assertEquals("A", App.predict(App.nearestPoints(2, 2, 5)));
        assertEquals("B", App.predict(App.nearestPoints(8, 3, 5)));
        assertEquals("C", App.predict(App.nearestPoints(5, 4.7, 5)));
    }

    @Test
    public void majorityCanOutvoteClosestPoint() {
        List<Point> neighbors = List.of(
                new Point(1, 0, "C"), new Point(2, 0, "A"), new Point(3, 0, "A"));
        assertEquals("A", App.predict(neighbors));
    }

    @Test
    public void closestNeighborBreaksTie() {
        assertEquals("B", App.predict(App.nearestPoints(6.6, 4.1, 24)));
    }

    @Test
    public void rejectsInvalidK() {
        assertThrows(IllegalArgumentException.class, () -> App.nearestPoints(1, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> App.nearestPoints(1, 2, 25));
    }
}
