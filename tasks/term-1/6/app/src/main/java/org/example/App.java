package org.example;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class App {

    public static void main(String[] args) throws IOException {

        Locale.setDefault(Locale.US);

        List<Point> points = List.of(
                // Class A
                new Point(1, 2, "A"),
                new Point(2, 1, "A"),
                new Point(2, 3, "A"),
                new Point(3, 2, "A"),
                new Point(3, 4, "A"),
                new Point(4, 3, "A"),

                // Class B
                new Point(7, 8, "B"),
                new Point(8, 7, "B"),
                new Point(8, 9, "B"),
                new Point(9, 8, "B"),
                new Point(9, 10, "B"),
                new Point(10, 9, "B"),

                // Class C
                new Point(7, 2, "C"),
                new Point(8, 1, "C"),
                new Point(8, 3, "C"),
                new Point(9, 2, "C"),
                new Point(9, 4, "C"),
                new Point(10, 3, "C")
        );

        double x = 4.5;
        double y = 3.0;
        int k = 3;

        if (args.length != 0 && args.length != 3) {
            System.out.println("Usage: App <x> <y> <k>");
            return;
        }

        try {
            if (args.length == 3) {
                x = Double.parseDouble(args[0]);
                y = Double.parseDouble(args[1]);
                k = Integer.parseInt(args[2]);
            }

            if (!Double.isFinite(x) || !Double.isFinite(y)
                    || x < 0 || x > 12 || y < 0 || y > 12) {
                throw new IllegalArgumentException(
                        "Coordinates must be between 0 and 12"
                );
            }

            Point target = new Point(x, y);

            KNNClassifier classifier =
                    new KNNClassifier(points, k);

            String predicted = classifier.classify(target);

            List<Point> neighbors =
                    classifier.findNeighbors(target);

            System.out.printf("New point: (%.2f, %.2f)%n", x, y);
            System.out.println("k = " + k);

            System.out.println("\nNearest neighbors:");

            for (Point neighbor : neighbors) {
                System.out.printf(
                        "(%.2f, %.2f), class=%s, distance=%.3f%n",
                        neighbor.x(),
                        neighbor.y(),
                        neighbor.label(),
                        neighbor.distanceTo(target)
                );
            }

            System.out.println("\nPredicted class: " + predicted);

            PlotGenerator.save(
                    points,
                    target,
                    predicted,
                    neighbors,
                    "knn_plot.png"
            );

            System.out.println("Plot saved to knn_plot.png");

        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}