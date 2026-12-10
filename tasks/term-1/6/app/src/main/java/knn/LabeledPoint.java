package knn;

import java.util.Objects;

public final class LabeledPoint {
    private final Point point;
    private final int classId;

    public LabeledPoint(Point point, int classId) {
        this.point = Objects.requireNonNull(point, "Point must not be null.");
        this.classId = classId;
    }

    public Point getPoint() {
        return point;
    }

    public int getClassId() {
        return classId;
    }
}
