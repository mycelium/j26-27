package org.example;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;

public class App {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int PADDING = 50;

    record Point(double x, double y, String label) {}

    private static final List<Point> SAMPLE = List.of(
            new Point(1.0, 1.0, "red"), new Point(1.5, 2.0, "red"),
            new Point(2.0, 1.2, "red"), new Point(2.3, 2.1, "red"),
            new Point(5.0, 5.0, "green"), new Point(5.5, 6.0, "green"),
            new Point(6.0, 5.2, "green"), new Point(6.3, 6.1, "green"),
            new Point(1.0, 6.0, "blue"), new Point(1.5, 5.2, "blue"),
            new Point(2.0, 6.3, "blue"), new Point(2.4, 5.8, "blue"));

    public static void main(String[] args) throws IOException {
        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);
        List<Point> points = new ArrayList<>(SAMPLE);
        points.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.y() - y)));
        // For k = 3 the closest point wins unless both other neighbors agree.
        String label = points.get(1).label().equals(points.get(2).label())
                ? points.get(1).label() : points.get(0).label();
        System.out.println(label);
        writePlot(points, x, y, label, Path.of("knn-plot.png"));
    }
    private static void writePlot(List<Point> points, double inputX, double inputY, String predicted,
                                 Path output) throws IOException {
        double minX = points.stream().mapToDouble(Point::x).min().orElseThrow();
        double maxX = points.stream().mapToDouble(Point::x).max().orElseThrow();
        double minY = points.stream().mapToDouble(Point::y).min().orElseThrow();
        double maxY = points.stream().mapToDouble(Point::y).max().orElseThrow();
        minX = Math.min(minX, inputX); maxX = Math.max(maxX, inputX);
        minY = Math.min(minY, inputY); maxY = Math.max(maxY, inputY);
        double spanX = Math.max(maxX - minX, 1.0) * 1.1;
        double spanY = Math.max(maxY - minY, 1.0) * 1.1;
        minX -= (spanX - (maxX - minX)) / 2; minY -= (spanY - (maxY - minY)) / 2;
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE); g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setColor(Color.LIGHT_GRAY);
            g.drawLine(PADDING, HEIGHT - PADDING, WIDTH - PADDING, HEIGHT - PADDING);
            g.drawLine(PADDING, PADDING, PADDING, HEIGHT - PADDING);
            g.setColor(Color.DARK_GRAY);
            g.drawString("x", WIDTH - PADDING + 12, HEIGHT - PADDING + 5);
            g.drawString("y", PADDING - 5, PADDING - 12);
            for (Point point : points) {
                g.setColor(colorFor(point.label()));
                int px = pixelX(point.x(), minX, spanX);
                int py = pixelY(point.y(), minY, spanY);
                g.fillOval(px - 6, py - 6, 12, 12);
                g.drawString(point.label(), px + 8, py - 7);
            }
            int px = pixelX(inputX, minX, spanX), py = pixelY(inputY, minY, spanY);
            g.setColor(Color.BLACK); g.drawOval(px - 9, py - 9, 18, 18);
            g.drawString("input: " + predicted, px + 12, py + 4);
        } finally {
            g.dispose();
        }
        if (!ImageIO.write(image, "png", output.toFile())) {
            throw new IOException("PNG image writer is unavailable");
        }
    }

    private static int pixelX(double x, double min, double span) {
        return PADDING + (int) ((x - min) / span * (WIDTH - 2 * PADDING));
    }

    private static int pixelY(double y, double min, double span) {
        return HEIGHT - PADDING - (int) ((y - min) / span * (HEIGHT - 2 * PADDING));
    }

    private static Color colorFor(String label) {
        return switch (label) {
            case "red" -> new Color(210, 55, 55);
            case "green" -> new Color(35, 145, 75);
            case "blue" -> new Color(55, 100, 210);
            default -> throw new IllegalArgumentException(label);
        };
    }
}
