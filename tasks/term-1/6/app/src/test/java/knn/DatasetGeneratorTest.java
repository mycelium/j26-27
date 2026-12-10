package knn;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DatasetGeneratorTest {
    @Test
    public void createsTheRequestedNumberOfDeterministicSamples() {
        LabeledPoint[] first = DatasetGenerator.generate(3, 5, 4, 0, 42);
        LabeledPoint[] second = DatasetGenerator.generate(3, 5, 4, 0, 42);

        assertEquals(15, first.length);
        for (int i = 0; i < first.length; i++) {
            assertEquals(first[i].getClassId(), second[i].getClassId());
            assertEquals(first[i].getPoint().getX(), second[i].getPoint().getX(), 0);
            assertEquals(first[i].getPoint().getY(), second[i].getPoint().getY(), 0);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsDatasetSizeOverflow() {
        DatasetGenerator.generate(Integer.MAX_VALUE, 2, 1, 1, 1);
    }
}
