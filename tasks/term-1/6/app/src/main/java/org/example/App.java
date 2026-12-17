package org.example;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

public class App {
    static final List<Point> points = List.of(
            new Point(1, 2, "A"), new Point(1.5, 3.6, "A"), new Point(2, 1, "A"),
            new Point(2.4, 2.8, "A"), new Point(2.8, 4.5, "A"), new Point(3.2, 1.8, "A"),
            new Point(3.8, 4.2, "A"), new Point(4.2, 3.2, "A"),

            new Point(6.6, 4.1, "B"), new Point(6.2, 2.5, "B"), new Point(7, 1.4, "B"),
            new Point(7.5, 3.2, "B"), new Point(7.9, 4.7, "B"), new Point(8.3, 2, "B"),
            new Point(9, 3.8, "B"), new Point(9.2, 1, "B"),

            new Point(3.1, 7.5, "C"), new Point(4.2, 6, "C"), new Point(4.5, 8.6, "C"),
            new Point(5, 5.3, "C"), new Point(5.2, 7.2, "C"), new Point(5.7, 5.8, "C"),
            new Point(6.3, 8.8, "C"), new Point(6.9, 7, "C")
    );

    public static void main(String[] args) throws IOException {
        if (args.length != 0 && args.length != 2 && args.length != 3) {
            System.out.println("Usage: App x y [k]");
            return;
        }

        try {
            double x = args.length == 0 ? 5 : Double.parseDouble(args[0]);
            double y = args.length == 0 ? 4.7 : Double.parseDouble(args[1]);
            int k = args.length == 3 ? Integer.parseInt(args[2]) : 5;

            List<Point> neighbors = nearestPoints(x, y, k);
            String label = predict(neighbors);
            System.out.println("Class: " + label);
            Plot.save(points, neighbors, new Point(x, y, label));
        } catch (NumberFormatException e) {
            System.out.println("Enter numeric coordinates and an integer k.");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    static List<Point> nearestPoints(double x, double y, int k) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Coordinates must be finite.");
        }
        if (k < 1 || k > points.size()) {
            throw new IllegalArgumentException("Choose k from 1 to " + points.size());
        }

        List<Point> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble(point -> Math.hypot(point.x() - x, point.y() - y)));
        return sorted.subList(0, k);
    }

    static String predict(List<Point> neighbors) {
        var votes = new HashMap<String, Integer>();
        for (Point point : neighbors) {
            votes.merge(point.label(), 1, Integer::sum);
        }

        String winner = neighbors.getFirst().label();
        for (Point point : neighbors) {
            if (votes.get(point.label()) > votes.get(winner)) {
                winner = point.label();
            }
        }
        return winner;
    }
}

record Point(double x, double y, String label) {}
