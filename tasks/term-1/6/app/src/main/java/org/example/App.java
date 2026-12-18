package org.example;

import org.classifier.Knn;
import org.classifier.Point;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

public class App {

    public static void main(String[] args) throws IOException {
        Point[] points = {
                new Point(1, 2), new Point(2, 1), new Point(2, 3),
                new Point(3, 2), new Point(3, 3),

                new Point(7, 2), new Point(8, 1), new Point(8, 3),
                new Point(9, 2), new Point(9, 3),

                new Point(4, 7), new Point(5, 6), new Point(5, 8),
                new Point(6, 7), new Point(6, 8)
        };

        String[] labels = {
                "A", "A", "A", "A", "A",
                "B", "B", "B", "B", "B",
                "C", "C", "C", "C", "C"
        };

        int k = 3;
        Point[] newPoints = {
                new Point(2.5, 2.5),
                new Point(7.5, 2.5),
                new Point(5, 7)
        };

        String fileName = "knn.png";

        Knn knn = new Knn(points, labels);
        String[] predictions = new String[newPoints.length];

        for (int i = 0; i < newPoints.length; i++) {
            predictions[i] = knn.classify(newPoints[i], k);
            System.out.println(newPoints[i] + " -> class " + predictions[i]);
        }

        drawGraph(points, labels, newPoints, predictions, fileName);
        System.out.println("Graph saved to " + fileName);
    }

    public static void drawGraph(Point[] points, String[] labels,
                                 Point[] newPoints, String[] predictions,
                                 String fileName) throws IOException {

        int width = 720;
        int height = 500;
        int left = 60;
        int right = 550;
        int top = 45;
        int bottom = 445;

        // Find the visible range, including the new points.
        double minX = points[0].x();
        double maxX = minX;
        double minY = points[0].y();
        double maxY = minY;

        for (Point point : points) {
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minY = Math.min(minY, point.y());
            maxY = Math.max(maxY, point.y());
        }
        for (Point point : newPoints) {
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minY = Math.min(minY, point.y());
            maxY = Math.max(maxY, point.y());
        }

        minX = Math.floor(minX) - 1;
        maxX = Math.ceil(maxX) + 1;
        minY = Math.floor(minY) - 1;
        maxY = Math.ceil(maxY) + 1;

        Color[] colors = {
                new Color(34, 111, 183),
                new Color(201, 74, 56),
                new Color(44, 151, 96),
                Color.ORANGE, Color.MAGENTA, Color.CYAN
        };

        Map<String, Color> classColors = new LinkedHashMap<>();
        for (String label : labels) {
            if (!classColors.containsKey(label)) {
                classColors.put(label, colors[classColors.size() % colors.length]);
            }
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 19));
        g.drawString("K-nearest neighbors", left, 28);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));

        // Grid and coordinate labels.
        for (int i = 0; i <= 5; i++) {
            int x = left + i * (right - left) / 5;
            int y = bottom - i * (bottom - top) / 5;

            g.setColor(new Color(225, 225, 225));
            g.drawLine(x, top, x, bottom);
            g.drawLine(left, y, right, y);

            g.setColor(Color.DARK_GRAY);
            g.drawString(String.format(java.util.Locale.ROOT, "%.1f",
                    minX + i * (maxX - minX) / 5), x - 12, bottom + 19);
            g.drawString(String.format(java.util.Locale.ROOT, "%.1f",
                    minY + i * (maxY - minY) / 5), left - 38, y + 4);
        }

        g.setColor(Color.BLACK);
        g.drawRect(left, top, right - left, bottom - top);
        g.drawString("x", right + 25, bottom + 19);
        g.drawString("y", left - 30, top - 14);

        // Training points are circles, classified points are squares.
        for (int i = 0; i < points.length; i++) {
            int x = left + (int) ((points[i].x() - minX) / (maxX - minX) * (right - left));
            int y = bottom - (int) ((points[i].y() - minY) / (maxY - minY) * (bottom - top));

            g.setColor(classColors.get(labels[i]));
            g.fillOval(x - 5, y - 5, 10, 10);
        }

        for (int i = 0; i < newPoints.length; i++) {
            int x = left + (int) ((newPoints[i].x() - minX) / (maxX - minX) * (right - left));
            int y = bottom - (int) ((newPoints[i].y() - minY) / (maxY - minY) * (bottom - top));

            g.setColor(classColors.get(predictions[i]));
            g.fillRect(x - 6, y - 6, 12, 12);
            g.setColor(Color.BLACK);
            g.drawRect(x - 6, y - 6, 12, 12);
            g.drawString(predictions[i], x + 10, y - 9);
        }

        int legendY = 75;
        for (String label : classColors.keySet()) {
            g.setColor(classColors.get(label));
            g.fillOval(575, legendY - 9, 10, 10);
            g.setColor(Color.BLACK);
            g.drawString("Class " + label, 594, legendY);
            legendY += 24;
        }

        g.setColor(Color.BLACK);
        g.drawRect(575, legendY + 9, 11, 11);
        g.drawString("New point", 594, legendY + 19);

        g.dispose();
        ImageIO.write(image, "png", new File(fileName));
    }
}
