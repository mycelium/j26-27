package spbpu.konotopov;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class App {
    record Point(double x, double y, String label) {}

    static final List<Point> POINTS = List.of(
            new Point(1, 2, "A"), new Point(2, 1, "A"),
            new Point(2, 3, "A"), new Point(3, 2, "A"),
            new Point(7, 2, "B"), new Point(8, 1, "B"),
            new Point(8, 3, "B"), new Point(9, 2, "B"),
            new Point(4, 8, "C"), new Point(5, 7, "C"),
            new Point(5, 9, "C"), new Point(6, 8, "C")
    );

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Укажите координаты x y и, при необходимости, число соседей k.");
            return;
        }

        try {
            double x = Double.parseDouble(args[0]);
            double y = Double.parseDouble(args[1]);
            int k = args.length == 3 ? Integer.parseInt(args[2]) : 3;
            String label = classify(POINTS, x, y, k);
            System.out.println("Класс точки: " + label);
            drawPlot(new Point(x, y, label), k);
        } catch (NumberFormatException e) {
            System.err.println("Координаты должны быть числами, k — целым числом.");
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
        }
    }

    static String classify(List<Point> points, double x, double y, int k) {
        if (k < 1 || k > points.size()) {
            throw new IllegalArgumentException("Число соседей должно быть от 1 до " + points.size());
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Координаты должны быть конечными числами.");
        }

        List<Point> neighbors = new ArrayList<>(points);
        neighbors.sort(Comparator.comparingDouble(p -> Math.hypot(p.x - x, p.y - y)));

        Map<String, Integer> votes = new LinkedHashMap<>();
        for (Point point : neighbors.subList(0, k)) {
            votes.merge(point.label, 1, Integer::sum);
        }
        return Collections.max(votes.entrySet(), Map.Entry.comparingByValue()).getKey();
    }

    private static void drawPlot(Point query, int k) throws IOException {
        BufferedImage image = new BufferedImage(620, 640, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setColor(Color.DARK_GRAY);
        g.setFont(new Font("Arial", Font.BOLD, 19));
        g.drawString("k = " + k + "     x = " + query.x + "     y = " + query.y, 65, 35);

        double min = Math.min(0, Math.floor(Math.min(query.x, query.y)));
        double step = Math.ceil((Math.max(10, Math.max(query.x, query.y)) - min) / 10);
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        for (int i = 0; i <= 10; i++) {
            int x = 65 + i * 50;
            int y = 565 - i * 50;
            g.setColor(new Color(220, 225, 232));
            g.drawLine(x, 65, x, 565);
            g.drawLine(65, y, 565, y);
            g.setColor(Color.DARK_GRAY);
            String tick = String.valueOf((long) (min + i * step));
            g.drawString(tick, x - 5, 590);
            g.drawString(tick, 32, y + 5);
        }
        g.drawString("x", 590, 570);
        g.drawString("y", 60, 52);

        Map<String, Color> colors = Map.of("A", new Color(32, 102, 200),
                "B", new Color(209, 78, 28), "C", new Color(0, 130, 104));
        for (Point point : POINTS) {
            int x = 65 + (int) Math.round((point.x - min) / step * 50);
            int y = 565 - (int) Math.round((point.y - min) / step * 50);
            g.setColor(colors.get(point.label));
            g.fillOval(x - 6, y - 6, 12, 12);
            g.drawString(point.label, x + 10, y + 5);
        }
        int x = 65 + (int) Math.round((query.x - min) / step * 50);
        int y = 565 - (int) Math.round((query.y - min) / step * 50);
        g.setColor(Color.BLACK);
        g.drawOval(x - 12, y - 12, 24, 24);
        g.drawLine(x - 6, y, x + 6, y);
        g.drawLine(x, y - 6, x, y + 6);
        g.dispose();

        File file = new File("knn.png");
        ImageIO.write(image, "png", file);
        System.out.println("График: " + file.getAbsolutePath());
    }
}
