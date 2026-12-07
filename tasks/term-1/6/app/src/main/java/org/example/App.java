




package org.example;

import java.util.Arrays;
import java.util.List;
import java.util.Comparator;

public class App {
    record Point(double x, double y, String label) {}

    public static void main(String[] args) {
        List<Point> points = Arrays.asList(
                new Point(1, 1, "A"), new Point(2, 1, "A"),
                new Point(1, 3, "A"), new Point(3, 2, "A"),
                new Point(7, 1, "B"), new Point(8, 2, "B"),
                new Point(9, 1, "B"), new Point(8, 3, "B"),
                new Point(4, 7, "C"), new Point(5, 8, "C"),
                new Point(6, 7, "C"), new Point(5, 9, "C")
        );

        double x = 2;
        double y = 2;

        points.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.y() - y)));
        System.out.println("Nearest: " + points.get(0).label());
    }
}
