package knn;

import java.util.Objects;

public final class Point {
    private final double x;
    private final double y;

    public Point(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Point coordinates must be finite.");
        }
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double distanceTo(Point other, DistanceMetric metric) {
        Objects.requireNonNull(other, "Other point must not be null.");
        Objects.requireNonNull(metric, "Distance metric must not be null.");

        double dx = Math.abs(x - other.x);
        double dy = Math.abs(y - other.y);
        return switch (metric) {
            case L1 -> dx + dy;
            case L2 -> Math.hypot(dx, dy);
        };
    }
}
