package org.example;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public class KNN {
    record Point(double x, double y, String label) {}

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.out.println("Укажите две координаты x и y");
            return;
        }
        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);
        int k = 3;
        List<Point> points = Arrays.asList(
                new Point(1, 1, "A"), new Point(2, 2, "A"),
                new Point(1, 3, "A"), new Point(3, 1, "A"),
                new Point(7, 2, "B"), new Point(8, 1, "B"),
                new Point(9, 3, "B"), new Point(8, 3, "B"),
                new Point(4, 7, "C"), new Point(5, 9, "C"),
                new Point(6, 8, "C"), new Point(5, 7, "C")
        );

        points.sort(Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.y() - y)));
        List<Point> neighbors = points.subList(0, k);
        Map<String, Integer> votes = new HashMap<>();
        for (Point p : neighbors) {
            votes.merge(p.label(), 1, Integer::sum);
        }

        // При равенстве голосов сохраняем класс более близкого соседа.
        String result = neighbors.getFirst().label();
        for (Point p : neighbors) {
            if (votes.get(p.label()) > votes.get(result)) {
                result = p.label();
            }
        }
        System.out.println("Class: " + result);
        drawPlot(points, k, new Point(x, y, result));
    }

    private static void drawPlot(List<Point> points, int k, Point query) throws IOException {
        BufferedImage image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 600, 600);
        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        Map<String, Color> colors = Map.of("A", new Color(0xDC424C),
                "B", new Color(0x2463CC), "C", new Color(0x008458));

        // Одинаковый масштаб по обеим осям, включая точку за пределами 0..10.
        double min = Math.min(0, Math.floor(Math.min(query.x(), query.y())));
        double max = Math.max(10, Math.ceil(Math.max(query.x(), query.y())));
        double scale = 480 / (max - min);
        for (int i = 0; i <= 5; i++) {
            int offset = i * 96;
            g.setColor(new Color(0xDDE4EB));
            g.drawLine(70 + offset, 40, 70 + offset, 520);
            g.drawLine(70, 520 - offset, 550, 520 - offset);
            String tick = String.format("%.1f", min + i * (max - min) / 5);
            int width = g.getFontMetrics().stringWidth(tick);
            g.setColor(Color.DARK_GRAY);
            g.drawString(tick, 70 + offset - width / 2, 542);
            g.drawString(tick, 58 - width, 525 - offset);
        }
        g.drawString("x", 568, 525);
        g.drawString("y", 66, 25);

        int qx = 70 + (int) Math.round((query.x() - min) * scale);
        int qy = 520 - (int) Math.round((query.y() - min) * scale);
        g.setStroke(new BasicStroke(2));
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            int px = 70 + (int) Math.round((p.x() - min) * scale);
            int py = 520 - (int) Math.round((p.y() - min) * scale);
            if (i < k) {
                g.setColor(Color.GRAY);
                g.drawLine(qx, qy, px, py);
            }
            g.setColor(colors.get(p.label()));
            g.fillOval(px - 7, py - 7, 14, 14);
        }
        g.setColor(Color.BLACK);
        g.drawOval(qx - 11, qy - 11, 22, 22);
        g.drawLine(qx - 6, qy, qx + 6, qy);
        g.drawLine(qx, qy - 6, qx, qy + 6);
        g.drawString("Класс точки: " + query.label(), 410, 578);
        int left = 70;
        for (String label : List.of("A", "B", "C")) {
            g.setColor(colors.get(label));
            g.fillOval(left, 566, 14, 14);
            g.drawString("Класс " + label, left + 21, 578);
            left += 105;
        }
        g.dispose();
        ImageIO.write(image, "png", new File("knn.png"));
    }
}
