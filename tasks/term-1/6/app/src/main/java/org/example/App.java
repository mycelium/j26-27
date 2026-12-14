package org.example;

public class App {
    static final int K = 3;

    static final Point[] points = {
        new Point(1, 1, 'A'),
        new Point(2, 1, 'A'),
        new Point(2, 3, 'A'),
        new Point(3, 2, 'A'),

        new Point(7, 2, 'B'),
        new Point(8, 1, 'B'),
        new Point(8, 3, 'B'),
        new Point(9, 2, 'B'),

        new Point(4, 7, 'C'),
        new Point(5, 9, 'C'),
        new Point(6, 7, 'C'),
        new Point(5, 6, 'C')
    };

    static double distanceSquared(Point point, double x, double y) {
        double dx = point.x - x;
        double dy = point.y - y;
        return dx * dx + dy * dy;
    }

    static char classify(double x, double y) {
        boolean[] used = new boolean[points.length];
        char[] neighbors = new char[K];

        for (int i = 0; i < K; i++) {
            int nearest = -1;
            double minDistance = 0;

            for (int j = 0; j < points.length; j++) {
                if (used[j]) {
                    continue;
                }

                double distance = distanceSquared(points[j], x, y);
                if (nearest == -1 || distance < minDistance) {
                    nearest = j;
                    minDistance = distance;
                }
            }

            used[nearest] = true;
            neighbors[i] = points[nearest].label;
        }
        
        if (neighbors[1] == neighbors[2]) {
            return neighbors[1];
        }
        return neighbors[0];
    }

    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Enter two coordinates, for example: 3 3");
            return;
        }

        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);

        System.out.println("Class: " + classify(x, y));
    }
}

class Point {
    double x;
    double y;
    char label;

    Point(double x, double y, char label) {
        this.x = x;
        this.y = y;
        this.label = label;
    }
}