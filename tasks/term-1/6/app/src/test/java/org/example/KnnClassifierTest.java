package org.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class KnnClassifierTest {

    private final KnnClassifier knn = new KnnClassifier(List.of(
            new Point(1, 0, "A"),
            new Point(-2, 0, "B"),
            new Point(10, 10, "C"),
            new Point(11, 10, "C")));

    @Test void classifiesByMajority() {
        assertEquals("C", knn.classify(9, 9, 3));
    }

    @Test void breaksTieByNearestNeighbor() {
        assertEquals("A", knn.classify(0, 0, 2));
        assertEquals("B", knn.classify(-1, 0, 2));
    }

    @Test void rejectsWrongK() {
        assertThrows(IllegalArgumentException.class, () -> knn.classify(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> knn.classify(0, 0, 5));
    }
}