package org.example;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class AppTest {
    private final List<App.Sample> samples = List.of(
            new App.Sample(new App.Point(1, 0), "A"),
            new App.Sample(new App.Point(2, 0), "B"),
            new App.Sample(new App.Point(3, 0), "B"),
            new App.Sample(new App.Point(9, 0), "C")
    );

    @Test
    public void majorityAmongNearestNeighborsWins() {
        assertEquals("B", App.classify(samples, new App.Point(0, 0), 3));
    }

    @Test
    public void closestNeighborBreaksVoteTie() {
        assertEquals("A", App.classify(samples, new App.Point(0, 0), 2));
    }

    @Test
    public void equalDistancesKeepSampleOrder() {
        var query = new App.Point(0, 0);
        var first = new App.Sample(new App.Point(-1, 0), "B");
        var second = new App.Sample(new App.Point(1, 0), "A");
        var equidistantSamples = List.of(first, second);

        assertEquals("B", App.classify(equidistantSamples, query, 1));
        assertEquals("B", App.classify(equidistantSamples, query, 2));
        assertEquals("A", App.classify(equidistantSamples.reversed(), query, 1));
        assertEquals("A", App.classify(equidistantSamples.reversed(), query, 2));
    }

    @Test
    public void kMustBeInSampleRange() {
        var query = new App.Point(0, 0);

        assertThrows(IllegalArgumentException.class, () -> App.classify(samples, query, 0));
        assertThrows(IllegalArgumentException.class, () -> App.classify(samples, query, samples.size() + 1));
        assertEquals("B", App.classify(samples, query, samples.size()));
    }
}
