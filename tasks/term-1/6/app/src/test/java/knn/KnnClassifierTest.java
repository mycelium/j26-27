package knn;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class KnnClassifierTest {
    @Test
    public void predictsTheNearestClass() {
        KnnClassifier classifier = new KnnClassifier(
                new LabeledPoint[] {
                        labeledPoint(0, 0, 1),
                        labeledPoint(10, 10, 2)
                },
                1,
                DistanceMetric.L2
        );

        assertEquals(1, classifier.predict(new Point(1, 1)));
        assertEquals(2, classifier.predict(new Point(9, 9)));
    }

    @Test
    public void usesMajorityVoteAndBreaksTiesByClassId() {
        LabeledPoint[] data = {
                labeledPoint(-1, 0, 2),
                labeledPoint(1, 0, 1),
                labeledPoint(0, 2, 1)
        };

        assertEquals(1, new KnnClassifier(data, 3, DistanceMetric.L2).predict(new Point(0, 0)));
        assertEquals(1, new KnnClassifier(data, 2, DistanceMetric.L2).predict(new Point(0, 0)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsKGreaterThanTrainingSize() {
        new KnnClassifier(new LabeledPoint[] {labeledPoint(0, 0, 1)}, 2, DistanceMetric.L2);
    }

    private static LabeledPoint labeledPoint(double x, double y, int classId) {
        return new LabeledPoint(new Point(x, y), classId);
    }
}
