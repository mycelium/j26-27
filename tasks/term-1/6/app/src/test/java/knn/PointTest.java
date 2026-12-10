package knn;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PointTest {
    @Test
    public void computesL1AndL2Distances() {
        Point origin = new Point(0, 0);
        Point point = new Point(3, 4);

        assertEquals(7.0, origin.distanceTo(point, DistanceMetric.L1), 1e-12);
        assertEquals(5.0, origin.distanceTo(point, DistanceMetric.L2), 1e-12);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNonFiniteCoordinates() {
        new Point(Double.NaN, 0);
    }
}
