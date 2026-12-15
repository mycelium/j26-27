package spbpu.konotopov;

import org.junit.Test;
import spbpu.konotopov.App.Point;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class AppTest {
    private final List<Point> points = List.of(
            new Point(0, 1, "A"),
            new Point(2, 0, "B"),
            new Point(0, 3, "B"),
            new Point(4, 4, "C")
    );

    @Test
    public void oneNeighborDeterminesClass() {
        assertEquals("C", App.classify(points, 4, 3.5, 1));
    }

    @Test
    public void majorityWinsAmongThreeNeighbors() {
        assertEquals("B", App.classify(points, 0, 0, 3));
    }

    @Test
    public void nearestNeighborBreaksTie() {
        assertEquals("A", App.classify(points, 0, 0, 2));
    }

    @Test
    public void rejectsInvalidNeighborCount() {
        assertThrows(IllegalArgumentException.class, () -> App.classify(points, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> App.classify(points, 0, 0, 5));
    }
}
