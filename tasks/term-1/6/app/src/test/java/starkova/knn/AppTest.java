package starkova.knn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.List;
import org.junit.Test;

public class AppTest {
    @Test
    public void usesMajorityOfNearestNeighbors() {
        var samples = List.of(new App.Sample(0, 0, "A"), new App.Sample(1, 0, "B"),
                new App.Sample(0, 1, "B"), new App.Sample(20, 20, "C"));

        assertEquals("B", App.classify(samples, 0.1, 0, 3));
    }

    @Test
    public void choosesClosestClassInATie() {
        var samples = List.of(new App.Sample(3, 0, "A"), new App.Sample(1, 0, "B"));

        assertEquals("B", App.classify(samples, 0, 0, 2));
    }

    @Test
    public void rejectsInvalidK() {
        var samples = List.of(new App.Sample(0, 0, "A"));

        assertThrows(IllegalArgumentException.class, () -> App.classify(samples, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> App.classify(samples, 0, 0, 2));
    }
}
