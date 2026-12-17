
package org.example;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class App {

    private static final int K = 5;
    private static final int POINTS_PER_CLASS = 30;

    private static final int SIZE = 800;
    private static final int MARGIN = 70;

    private static final double TARGET_X = 4.5;
    private static final double TARGET_Y = 4.5;

    private static final Color COLOR_A = Color.RED;
    private static final Color COLOR_B = new Color(40, 160, 80);
    private static final Color COLOR_C = Color.BLUE;

    private static class Point {
        double x;
        double y;
        String label;

        Point(double x, double y, String label) {
            this.x = x;
            this.y = y;
            this.label = label;
        }
    }

    private static class Neighbor {
        Point point;
        double distance;

        Neighbor(Point point, double distance) {
            this.point = point;
            this.distance = distance;
        }
    }

    private static class PlotBounds {
        double min;
        double max;
        double scale;

        PlotBounds(List<Point> points, Point target) {
            min = Double.POSITIVE_INFINITY;
            max = Double.NEGATIVE_INFINITY;

            for (Point point : points) {
                min = Math.min(min, Math.min(point.x, point.y));
                max = Math.max(max, Math.max(point.x, point.y));
            }

            min = Math.min(min, Math.min(target.x, target.y));
            max = Math.max(max, Math.max(target.x, target.y));

            min -= 1;
            max += 1;

            scale = (SIZE - 2.0 * MARGIN) / (max - min);
        }

        int toPixelX(double x) {
            return MARGIN + (int) Math.round((x - min) * scale);
        }

        int toPixelY(double y) {
            return SIZE - MARGIN - (int) Math.round((y - min) * scale);
        }
    }

    private static List<Point> generateDataset() {
        Random random = new Random(42);
        List<Point> points = new ArrayList<>();

        generateClass(points, random, "A", 2, 2);
        generateClass(points, random, "B", 7, 3);
        generateClass(points, random, "C", 4, 7);

        return points;
    }

    private static void generateClass(List<Point> points, Random random,
                                      String label, double centerX,
                                      double centerY) {
        for (int i = 0; i < POINTS_PER_CLASS; i++) {
            double x = centerX + random.nextGaussian();
            double y = centerY + random.nextGaussian();

            points.add(new Point(x, y, label));
        }
    }

    private static double calculateDistance(Point first, Point second) {
        return Math.hypot(first.x - second.x, first.y - second.y);
    }

    private static List<Neighbor> findNeighbors(
            List<Point> points, Point target, int k) {

        if (k < 1 || k > points.size()) {
            throw new IllegalArgumentException("Invalid number of neighbors.");
        }

        List<Neighbor> neighbors = new ArrayList<>();

        for (Point point : points) {
            double distance = calculateDistance(point, target);
            neighbors.add(new Neighbor(point, distance));
        }

        neighbors.sort(Comparator.comparingDouble(n -> n.distance));

        return new ArrayList<>(neighbors.subList(0, k));
    }

    private static String classify(List<Neighbor> neighbors) {
        Map<String, Integer> votes = new LinkedHashMap<>();

        for (Neighbor neighbor : neighbors) {
            String label = neighbor.point.label;
            votes.put(label, votes.getOrDefault(label, 0) + 1);
        }

        String result = null;
        int maxVotes = 0;

        for (Map.Entry<String, Integer> entry : votes.entrySet()) {
            if (entry.getValue() > maxVotes) {
                maxVotes = entry.getValue();
                result = entry.getKey();
            }
        }

        return result;
    }

    private static Color getClassColor(String label) {
        return switch (label) {
            case "A" -> COLOR_A;
            case "B" -> COLOR_B;
            case "C" -> COLOR_C;
            default -> Color.BLACK;
        };
    }

    private static void drawGrid(Graphics2D g, PlotBounds bounds) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));

        double step = (bounds.max - bounds.min) / 10.0;

        for (int i = 0; i <= 10; i++) {
            double value = bounds.min + step * i;

            int x = bounds.toPixelX(value);
            int y = bounds.toPixelY(value);

            g.setColor(Color.LIGHT_GRAY);
            g.drawLine(x, MARGIN, x, SIZE - MARGIN);
            g.drawLine(MARGIN, y, SIZE - MARGIN, y);

            g.setColor(Color.BLACK);
            g.drawString(String.format("%.1f", value),
                    x - 12, SIZE - MARGIN + 20);
            g.drawString(String.format("%.1f", value),
                    MARGIN - 45, y + 5);
        }

        g.setColor(Color.BLACK);
        g.drawRect(MARGIN, MARGIN,
                SIZE - 2 * MARGIN, SIZE - 2 * MARGIN);
    }

    private static void drawPlot(List<Point> points, Point target,
                                 List<Neighbor> neighbors,
                                 String predictedClass) throws IOException {

        BufferedImage image = new BufferedImage(
                SIZE, SIZE, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = image.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, SIZE, SIZE);

        PlotBounds bounds = new PlotBounds(points, target);

        drawGrid(g, bounds);

        int targetX = bounds.toPixelX(target.x);
        int targetY = bounds.toPixelY(target.y);

        g.setColor(Color.GRAY);
        g.setStroke(new BasicStroke(1.5f));

        for (Neighbor neighbor : neighbors) {
            int x = bounds.toPixelX(neighbor.point.x);
            int y = bounds.toPixelY(neighbor.point.y);

            g.drawLine(targetX, targetY, x, y);
        }

        for (Point point : points) {
            int x = bounds.toPixelX(point.x);
            int y = bounds.toPixelY(point.y);

            g.setColor(getClassColor(point.label));
            g.fillOval(x - 5, y - 5, 10, 10);
        }

        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2));

        for (Neighbor neighbor : neighbors) {
            int x = bounds.toPixelX(neighbor.point.x);
            int y = bounds.toPixelY(neighbor.point.y);

            g.drawOval(x - 9, y - 9, 18, 18);
        }

        g.setColor(getClassColor(predictedClass));
        g.fillRect(targetX - 8, targetY - 8, 16, 16);

        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2));
        g.drawRect(targetX - 8, targetY - 8, 16, 16);

        drawLegend(g);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString("KNN classification, k = " + K
                + ", predicted class: " + predictedClass, MARGIN, 35);

        g.dispose();

        File file = new File("knn_plot.png");
        ImageIO.write(image, "png", file);

        System.out.println("Graph saved to: " + file.getAbsolutePath());
    }

    private static void drawLegend(Graphics2D g) {
        String[] labels = {"A", "B", "C"};
        Color[] colors = {COLOR_A, COLOR_B, COLOR_C};

        g.setFont(new Font("SansSerif", Font.PLAIN, 14));

        int x = MARGIN;
        int y = 55;

        for (int i = 0; i < labels.length; i++) {
            g.setColor(colors[i]);
            g.fillOval(x, y - 10, 12, 12);

            g.setColor(Color.BLACK);
            g.drawString("Class " + labels[i], x + 18, y);

            x += 100;
        }

        g.setColor(Color.BLACK);
        g.fillRect(x, y - 10, 12, 12);
        g.drawString("New point", x + 18, y);

        x += 115;

        g.drawOval(x, y - 10, 14, 14);
        g.drawString("Nearest neighbors", x + 20, y);
    }

    private static void printResult(Point target,
                                    List<Neighbor> neighbors,
                                    String predictedClass) {

        System.out.printf(
                "New point: (%.2f, %.2f)%n",
                target.x, target.y
        );

        System.out.println("\nNearest neighbors:");

        for (int i = 0; i < neighbors.size(); i++) {
            Neighbor neighbor = neighbors.get(i);

            System.out.printf(
                    "%d. (%.2f, %.2f), class %s, distance: %.3f%n",
                    i + 1,
                    neighbor.point.x,
                    neighbor.point.y,
                    neighbor.point.label,
                    neighbor.distance
            );
        }

        Map<String, Integer> votes = new HashMap<>();

        for (Neighbor neighbor : neighbors) {
            String label = neighbor.point.label;
            votes.put(label, votes.getOrDefault(label, 0) + 1);
        }

        System.out.println("\nClass votes:");

        for (String label : List.of("A", "B", "C")) {
            System.out.println(
                    "Class " + label + ": "
                            + votes.getOrDefault(label, 0)
            );
        }

        System.out.println("\nPredicted class: " + predictedClass);
    }

    public static void main(String[] args) {
        List<Point> dataset = generateDataset();

        Point target = new Point(TARGET_X, TARGET_Y, null);

        List<Neighbor> neighbors = findNeighbors(dataset, target, K);
        String predictedClass = classify(neighbors);

        System.out.println("Training dataset created.");
        System.out.println("Total points: " + dataset.size());
        System.out.println("Points per class: " + POINTS_PER_CLASS);
        System.out.println("Number of neighbors: " + K);

        printResult(target, neighbors, predictedClass);

        try {
            drawPlot(dataset, target, neighbors, predictedClass);
        } catch (IOException e) {
            System.err.println("Error creating graph: " + e.getMessage());
        }
    }
}
