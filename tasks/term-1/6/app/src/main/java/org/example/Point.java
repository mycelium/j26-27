package org.example;

public record Point(double x, double y) {
    public double distanceTo(Point other) {
        return Math.hypot(this.x - other.x, this.y - other.y);
    }
}