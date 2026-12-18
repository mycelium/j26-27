package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;

public class Chart {
    private static final int SIZE = 600;    // сторона области графика
    private static final int MARGIN = 50;   // поля для подписей
    private static final Color[] COLORS = {
            Color.RED, Color.BLUE, new Color(0, 150, 0), Color.ORANGE, Color.MAGENTA};

    public static void draw(List<Point> points, KnnClassifier knn,
                            double x, double y, int k, Path out) throws IOException {
        // границы по всем точкам, включая новую; масштаб по осям одинаковый
        double minX = x, maxX = x, minY = y, maxY = y;
        for (Point p : points) {
            minX = Math.min(minX, p.x());
            maxX = Math.max(maxX, p.x());
            minY = Math.min(minY, p.y());
            maxY = Math.max(maxY, p.y());
        }
        double span = Math.max(Math.max(maxX - minX, maxY - minY), 1) * 1.2;
        double left = (minX + maxX - span) / 2;
        double bottom = (minY + maxY - span) / 2;
        double scale = SIZE / span;

        List<String> labels = points.stream().map(Point::label).distinct().sorted().toList();

        BufferedImage img = new BufferedImage(SIZE + 2 * MARGIN, SIZE + 2 * MARGIN,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());

        // фон: области классов
        int cell = 4;
        for (int i = 0; i < SIZE; i += cell) {
            for (int j = 0; j < SIZE; j += cell) {
                double wx = left + (i + cell / 2.0) / scale;
                double wy = bottom + (SIZE - j - cell / 2.0) / scale;
                Color c = color(labels, knn.classify(wx, wy, k));
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 50));
                g.fillRect(MARGIN + i, MARGIN + j, cell, cell);
            }
        }

        // рамка и подписи осей
        g.setColor(Color.BLACK);
        g.drawRect(MARGIN, MARGIN, SIZE, SIZE);
        for (int t = 0; t <= 5; t++) {
            int offset = t * SIZE / 5;
            g.drawString(String.format("%.1f", left + span * t / 5),
                    MARGIN + offset - 10, MARGIN + SIZE + 20);
            g.drawString(String.format("%.1f", bottom + span * t / 5),
                    10, MARGIN + SIZE - offset + 5);
        }

        // обучающие точки
        for (Point p : points) {
            int px = MARGIN + (int) ((p.x() - left) * scale);
            int py = MARGIN + SIZE - (int) ((p.y() - bottom) * scale);
            g.setColor(color(labels, p.label()));
            g.fillOval(px - 6, py - 6, 12, 12);
        }

        // новая точка: чёрный квадрат
        int px = MARGIN + (int) ((x - left) * scale);
        int py = MARGIN + SIZE - (int) ((y - bottom) * scale);
        g.setColor(Color.BLACK);
        g.fillRect(px - 6, py - 6, 12, 12);
        g.drawString("новая: " + knn.classify(x, y, k), px + 10, py);

        // легенда
        for (int i = 0; i < labels.size(); i++) {
            g.setColor(color(labels, labels.get(i)));
            g.fillOval(MARGIN + i * 80, 20, 12, 12);
            g.drawString("класс " + labels.get(i), MARGIN + i * 80 + 18, 31);
        }

        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static Color color(List<String> labels, String label) {
        return COLORS[labels.indexOf(label) % COLORS.length];
    }
}