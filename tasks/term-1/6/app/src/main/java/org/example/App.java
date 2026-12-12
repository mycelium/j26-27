package org.example;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class App {

    static class Point {
        double x;
        double y;
        String label;

        Point(double x, double y, String label) {
            this.x = x;
            this.y = y;
            this.label = label;
        }
    }

    // reads points from csv: x,y,label (first line is the header)
    static List<Point> readPoints(String fileName) throws IOException {
        List<Point> points = new ArrayList<>();
        List<String> lines = Files.readAllLines(Paths.get(fileName));
        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(",");
            if (parts.length == 3) {
                points.add(new Point(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), parts[2].trim()));
            }
        }
        return points;
    }

    static double distance(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy);
    }

    // KNN: take k nearest points, the class with most votes wins
    static String classify(List<Point> points, Point p, int k) {
        List<Point> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble(q -> distance(p.x, p.y, q.x, q.y)));
        List<Point> nearest = sorted.subList(0, k);

        Map<String, Integer> votes = new HashMap<>();
        for (Point q : nearest) {
            votes.put(q.label, votes.getOrDefault(q.label, 0) + 1);
        }

        int max = 0;
        for (int v : votes.values()) {
            if (v > max) {
                max = v;
            }
        }

        // if two classes have max votes, the closer one wins
        // (nearest is sorted, so take the first point with max votes)
        for (Point q : nearest) {
            if (votes.get(q.label) == max) {
                return q.label;
            }
        }
        return null;
    }

    public static void main(String[] args) throws IOException {
        List<Point> points = readPoints("points.csv");

        // new point and k from args: x y k (if not given: point (5, 3) and k = 3)
        double x = 5;
        double y = 3;
        int k = 3;
        if (args.length >= 2) {
            x = Double.parseDouble(args[0]);
            y = Double.parseDouble(args[1]);
        }
        if (args.length >= 3) {
            k = Integer.parseInt(args[2]);
        }
        if (k < 1 || k > points.size()) {
            System.out.println("k must be from 1 to " + points.size());
            return;
        }

        Point newPoint = new Point(x, y, null);
        newPoint.label = classify(points, newPoint, k);
        System.out.println("Point (" + x + ", " + y + "), k = " + k + " -> class " + newPoint.label);

        drawPlot(points, newPoint, k, "knn.png");
        System.out.println("Plot saved to knn.png");
    }

    // ---------- plot ----------

    static final int SIZE = 600;
    static final int PAD = 50;

    static int px(double x) {
        return (int) (PAD + x / 10 * (SIZE - 2 * PAD));
    }

    static int py(double y) {
        return (int) (SIZE - PAD - y / 10 * (SIZE - 2 * PAD));
    }

    static Color color(String label) {
        if (label.equals("A")) return Color.RED;
        if (label.equals("B")) return Color.BLUE;
        return new Color(0, 150, 0); // C
    }

    static void drawPlot(List<Point> points, Point newPoint, int k, String fileName) throws IOException {
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, SIZE, SIZE);

        // grid and numbers from 0 to 10
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        for (int i = 0; i <= 10; i++) {
            g.setColor(Color.LIGHT_GRAY);
            g.drawLine(px(i), py(0), px(i), py(10));
            g.drawLine(px(0), py(i), px(10), py(i));
            g.setColor(Color.BLACK);
            g.drawString("" + i, px(i) - 3, py(0) + 18);
            g.drawString("" + i, px(0) - 20, py(i) + 4);
        }

        // points
        for (Point p : points) {
            g.setColor(color(p.label));
            g.fillOval(px(p.x) - 5, py(p.y) - 5, 10, 10);
        }

        // new point: a bigger square
        g.setColor(color(newPoint.label));
        g.fillRect(px(newPoint.x) - 7, py(newPoint.y) - 7, 14, 14);
        g.setColor(Color.BLACK);
        g.drawRect(px(newPoint.x) - 7, py(newPoint.y) - 7, 14, 14);

        // title
        g.drawString("KNN (k = " + k + "): red = A, blue = B, green = C, square = new point -> "
                + newPoint.label, PAD, 30);

        g.dispose();
        ImageIO.write(img, "png", new File(fileName));
    }
}
