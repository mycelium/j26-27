package org.example;

import java.util.Arrays;
import java.util.List;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

public class App {
    record Point(double x, double y, String label) {}

    public static void main(String[] args) throws IOException {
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
        drawPlot(points, x, y, label);
    }

    private static void drawPlot(List<Point> points, double x, double y, String label) throws IOException {
        BufferedImage image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        Map<String, Color> colors = Map.of(
                "A", Color.RED, "B", Color.BLUE, "C", new Color(0, 150, 0));

        double min = Math.min(0, Math.min(x, y));
        double max = Math.max(10, Math.max(x, y));
        double scale = 480 / (max - min);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 600, 600);

        g.setColor(Color.BLACK);
        g.drawRect(60, 40, 480, 480);
        g.drawString("x", 550, 525);
        g.drawString("y", 45, 30);
        for (int i = 0; i <= 5; i++) {
            int offset = i * 96;
            String tick = String.format("%.1f", min + (max - min) * i / 5);
            g.drawString(tick, 50 + offset, 538);
            g.drawString(tick, 15, 524 - offset);
        }

        for (Point p : points) {
            int px = 60 + (int) ((p.x() - min) * scale);
            int py = 520 - (int) ((p.y() - min) * scale);
            g.setColor(colors.get(p.label()));
            g.fillOval(px - 5, py - 5, 10, 10);
        }

        int px = 60 + (int) ((x - min) * scale);
        int py = 520 - (int) ((y - min) * scale);
        g.setColor(Color.BLACK);
        g.drawOval(px - 9, py - 9, 18, 18);
        g.drawLine(px - 6, py, px + 6, py);
        g.drawLine(px, py - 6, px, py + 6);

        int legendX = 60;
        for (String classLabel : List.of("A", "B", "C")) {
            g.setColor(colors.get(classLabel));
            g.fillOval(legendX, 565, 10, 10);
            g.setColor(Color.BLACK);
            g.drawString("Class " + classLabel, legendX + 15, 575);
            legendX += 100;
        }
        g.drawString("Query: " + label, 365, 575);
        g.dispose();
        ImageIO.write(image, "png", new File("knn.png"));
    }
}
