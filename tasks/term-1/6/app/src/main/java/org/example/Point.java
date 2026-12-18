package org.example;

public record Point(double x, double y, String label) {
    public double distanceTo(double px, double py) {
        return Math.hypot(x - px, y - py);
    }
}
