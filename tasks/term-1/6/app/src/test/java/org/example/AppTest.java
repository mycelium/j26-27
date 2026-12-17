
package org.example;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class AppTest {

    @Test
    public void testDistance() {
        App.Point first = new App.Point(0, 0, "RED");
        App.Point second = new App.Point(3, 4, "BLUE");

        assertEquals(5.0, App.distance(first, second), 0.0001);
    }

    @Test
    public void testRedClassification() {
        assertEquals(
                "RED",
                App.classify(App.createDataset(), 2.0, 2.0, 3)
        );
    }

    @Test
    public void testGreenClassification() {
        assertEquals(
                "GREEN",
                App.classify(App.createDataset(), 7.0, 2.0, 3)
        );
    }

    @Test
    public void testBlueClassification() {
        assertEquals(
                "BLUE",
                App.classify(App.createDataset(), 5.0, 7.0, 3)
        );
    }

    @Test
    public void testClassificationWithOneNeighbor() {
        assertEquals(
                "RED",
                App.classify(App.createDataset(), 1.1, 1.4, 1)
        );
    }

    @Test
    public void testInvalidK() {
        List<App.Point> dataset = App.createDataset();

        assertThrows(
                IllegalArgumentException.class,
                () -> App.classify(dataset, 2.0, 2.0, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> App.classify(dataset, 2.0, 2.0, dataset.size() + 1)
        );
    }

    @Test
    public void testEmptyDataset() {
        assertThrows(
                IllegalArgumentException.class,
                () -> App.classify(List.of(), 2.0, 2.0, 1)
        );
    }

    @Test
    public void testInvalidCoordinates() {
        assertThrows(
                IllegalArgumentException.class,
                () -> App.classify(
                        App.createDataset(),
                        Double.NaN,
                        2.0,
                        3
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> App.classify(
                        App.createDataset(),
                        2.0,
                        Double.POSITIVE_INFINITY,
                        3
                )
        );
    }

    @Test
    public void testPointWithInvalidCoordinates() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new App.Point(Double.NaN, 2.0, "RED")
        );
    }

    @Test
    public void testPointWithEmptyLabel() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new App.Point(2.0, 2.0, "")
        );
    }
}
