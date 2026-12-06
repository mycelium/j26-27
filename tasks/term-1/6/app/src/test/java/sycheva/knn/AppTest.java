package sycheva.knn;

import org.junit.Test;
import static org.junit.Assert.*;

import java.util.List;

public class AppTest {

    @Test
    public void distanceIsEuclidean() {
        App.Point p = new App.Point(0, 0, "A");
        assertEquals(5.0, App.distance(p, 3, 4), 1e-9);
    }

    @Test
    public void classifiesByNearestNeighbors() {
        List<App.Point> dataset = List.of(
            new App.Point(0, 0, "A"),
            new App.Point(1, 0, "A"),
            new App.Point(0, 1, "A"),
            new App.Point(10, 10, "B"),
            new App.Point(11, 10, "B")
        );
        assertEquals("A", App.classify(dataset, 0.5, 0.5, 3));
        assertEquals("B", App.classify(dataset, 10.5, 10, 1));
    }

    @Test
    public void majorityWinsOverSingleCloserPoint() {
        List<App.Point> dataset = List.of(
            new App.Point(0, 0, "A"),     
            new App.Point(2, 0, "B"),
            new App.Point(0, 2, "B"),
            new App.Point(-2, 0, "B")
        );
        assertEquals("A", App.classify(dataset, 0.1, 0, 1));  
        assertEquals("B", App.classify(dataset, 0.1, 0, 3));  
    }
}