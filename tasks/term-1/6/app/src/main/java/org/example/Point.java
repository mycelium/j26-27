package org.example;

public record Point(double x, double y, String label) {

    public Point(double x, double y) {
        this(x, y, null);
    }

    public double distanceTo(Point other) {
        return Math.hypot(
                x - other.x(),
                y - other.y()
        );
    }
}