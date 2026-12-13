package org.example;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Scanner;
import javax.imageio.ImageIO;

public class App {
    public static void main(String[] args) throws IOException {
        Point[] points = createPoints();
        int k = 3;
        double x;
        double y;

        try {
            if (args.length == 2) {
                x = Double.parseDouble(args[0]);
                y = Double.parseDouble(args[1]);
            } else if (args.length == 0) {
                Scanner scanner = new Scanner(System.in);
                scanner.useLocale(Locale.US);
                System.out.print("Введите x: ");
                x = scanner.nextDouble();
                System.out.print("Введите y: ");
                y = scanner.nextDouble();
            } else {
                System.out.println("Введите две координаты: x y");
                return;
            }
        } catch (IllegalArgumentException | java.util.NoSuchElementException e) {
            System.out.println("Координаты должны быть числами. Используйте точку для дробей.");
            return;
        }

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            System.out.println("Координаты должны быть конечными числами.");
            return;
        }

        Point newPoint = new Point(x, y, null);
        newPoint.label = classify(points, newPoint, k);

        System.out.println("k = " + k);
        System.out.println("Новая точка: (" + x + ", " + y + ")");
        System.out.println("Класс новой точки: " + newPoint.label);

        saveGraph(points, newPoint);
        System.out.println("График сохранен в graph.png");
    }

    public static Point[] createPoints() {
        return new Point[] {
            new Point(1, 1, "A"),
            new Point(2, 1, "A"),
            new Point(1, 2, "A"),
            new Point(2, 2, "A"),
            new Point(3, 2, "A"),
            new Point(7, 1, "B"),
            new Point(8, 1, "B"),
            new Point(7, 2, "B"),
            new Point(8, 2, "B"),
            new Point(9, 3, "B"),
            new Point(4, 7, "C"),
            new Point(5, 7, "C"),
            new Point(4, 8, "C"),
            new Point(5, 8, "C"),
            new Point(6, 9, "C")
        };
    }

    public static double distance(Point p1, Point p2) {
        double dx = p1.x - p2.x;
        double dy = p1.y - p2.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    public static String classify(Point[] points, Point newPoint, int k) {
        if (k < 1 || k > points.length) {
            throw new IllegalArgumentException("Неверное значение k");
        }

        Point[] sorted = points.clone();

        for (int i = 0; i < sorted.length - 1; i++) {
            for (int j = 0; j < sorted.length - 1 - i; j++) {
                if (distance(sorted[j], newPoint) > distance(sorted[j + 1], newPoint)) {
                    Point temp = sorted[j];
                    sorted[j] = sorted[j + 1];
                    sorted[j + 1] = temp;
                }
            }
        }

        String bestClass = sorted[0].label;
        int maxCount = 0;

        for (int i = 0; i < k; i++) {
            int count = 0;
            for (int j = 0; j < k; j++) {
                if (sorted[i].label.equals(sorted[j].label)) {
                    count++;
                }
            }

            if (count > maxCount) {
                maxCount = count;
                bestClass = sorted[i].label;
            }
        }

        return bestClass;
    }

    public static void saveGraph(Point[] points, Point newPoint) throws IOException {
        BufferedImage image = new BufferedImage(850, 680, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 850, 680);

        int left = 75;
        int top = 70;
        int size = 550;

        double min = Math.min(0, Math.floor(Math.min(newPoint.x, newPoint.y)));
        double max = Math.max(10, Math.ceil(Math.max(newPoint.x, newPoint.y)));
        for (Point point : points) {
            min = Math.min(min, Math.floor(Math.min(point.x, point.y)));
            max = Math.max(max, Math.ceil(Math.max(point.x, point.y)));
        }
        double scale = size / (max - min);

        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.setColor(Color.BLACK);
        g.drawString("K-Nearest Neighbors (KNN)", left, 36);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));

        for (int i = 0; i <= 10; i++) {
            int pixel = i * size / 10;
            double value = min + i * (max - min) / 10;
            String text = String.format(Locale.US, "%.1f", value);
            g.setColor(new Color(225, 225, 225));
            g.drawLine(left + pixel, top, left + pixel, top + size);
            g.drawLine(left, top + size - pixel, left + size, top + size - pixel);
            g.setColor(Color.DARK_GRAY);
            g.drawString(text, left + pixel - g.getFontMetrics().stringWidth(text) / 2, top + size + 22);
            g.drawString(text, left - 12 - g.getFontMetrics().stringWidth(text), top + size - pixel + 5);
        }

        g.setColor(Color.BLACK);
        g.drawRect(left, top, size, size);
        g.drawString("X", left + size + 12, top + size + 4);
        g.drawString("Y", left - 5, top - 12);

        for (Point point : points) {
            int px = left + (int) Math.round((point.x - min) * scale);
            int py = top + size - (int) Math.round((point.y - min) * scale);
            g.setColor(getColor(point.label));
            g.fillOval(px - 6, py - 6, 12, 12);
        }

        int px = left + (int) Math.round((newPoint.x - min) * scale);
        int py = top + size - (int) Math.round((newPoint.y - min) * scale);
        g.setColor(getColor(newPoint.label));
        g.fillOval(px - 9, py - 9, 18, 18);
        g.setStroke(new BasicStroke(2));
        g.setColor(Color.BLACK);
        g.drawOval(px - 9, py - 9, 18, 18);

        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("Classes", 660, 95);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        String[] classes = {"A", "B", "C"};
        for (int i = 0; i < classes.length; i++) {
            int y = 125 + i * 32;
            g.setColor(getColor(classes[i]));
            g.fillOval(660, y - 10, 12, 12);
            g.setColor(Color.BLACK);
            g.drawString("Class " + classes[i], 684, y);
        }
        g.setColor(getColor(newPoint.label));
        g.fillOval(657, 235, 18, 18);
        g.setColor(Color.BLACK);
        g.drawOval(657, 235, 18, 18);
        g.drawString("New point", 684, 249);
        g.drawString("Predicted: " + newPoint.label, 660, 279);
        g.dispose();

        ImageIO.write(image, "png", new File("graph.png"));
    }

    public static Color getColor(String label) {
        if (label.equals("A")) {
            return new Color(50, 105, 200);
        } else if (label.equals("B")) {
            return new Color(210, 65, 65);
        } else {
            return new Color(40, 150, 85);
        }
    }
}
