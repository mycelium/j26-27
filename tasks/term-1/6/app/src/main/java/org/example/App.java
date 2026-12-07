package org.example;

import java.util.Arrays;
import java.util.List;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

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

        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);

        points.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.y() - y)));

        int k = 3;
        Map<String, Integer> votes = new HashMap<>();
        for (int i = 0; i < k; i++) {
            String label = points.get(i).label();
            votes.put(label, votes.getOrDefault(label, 0) + 1);
        }

        String label = points.get(0).label();
        for (int i = 1; i < k; i++) {
            String candidate = points.get(i).label();
            if (votes.get(candidate) > votes.get(label)) {
                label = candidate;
            }
        }

        System.out.println("Class: " + label);
    }
}
