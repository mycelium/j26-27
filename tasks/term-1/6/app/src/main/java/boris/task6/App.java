package boris.task6;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Scanner;
import java.util.Locale;
import java.util.LinkedHashMap;

public class App {

    public static class Point {
        private final double x;
        private final double y;
        private final String label;
        public Point(double x, double y) {
            this(x, y, null);
        }
        public Point(double x, double y, String label) {
            this.x = x;
            this.y = y;
            this.label = label;
        }
        public double getX() {
            return x;
        }
        public double getY() {
            return y;
        }
        public String getLabel() {
            return label;
        }
        public double distanceTo(Point o) {
            return Math.hypot(x - o.x, y - o.y);
        }
        @Override
        public String toString() {
            return String.format(Locale.ROOT, "(%.2f; %.2f)%s", x, y, label == null ? "" : " [" + label + "]");
        }
    }

    public static class KnnClassifier {
        private final int k;
        private final List<Point> training;
        public KnnClassifier(int k, List<Point> training) {
            if (k <= 0) throw new IllegalArgumentException("k должно быть > 0");
            if (training == null || training.isEmpty()) {
                throw new IllegalArgumentException("Обучающая выборка пуста");
            }
            this.k = k;
            this.training = new ArrayList<>(training);
        }
        public List<Point> nearest(Point query) {
            int kk = Math.min(k, training.size());
            PriorityQueue<Point> heap = new PriorityQueue<>((a, b) -> Double.compare(query.distanceTo(b), query.distanceTo(a)));
            for (Point p : training) {
                if (heap.size() < kk) {
                    heap.offer(p);
                } else if (query.distanceTo(p) < query.distanceTo(heap.peek())) {
                    heap.poll();
                    heap.offer(p);
                }
            }
            List<Point> result = new ArrayList<>(heap);
            result.sort(Comparator.comparingDouble(query::distanceTo));
            return result;
        }
        public String classify(Point query) {
            List<Point> nearest = nearest(query);
            Map<String, Integer> votes = new HashMap<>();
            for (Point p : nearest) {
                votes.merge(p.getLabel(), 1, Integer::sum);
            }
            String winner = nearest.get(0).getLabel();
            for (Point p : nearest) {
                if (votes.get(p.getLabel()) > votes.get(winner)) {
                    winner = p.getLabel();
                }
            }
            return winner;
        }
    }

    public static class GraphPlotter {
        private static final int W = 800, H = 800, M = 60;
        private static final Color[] PALETTE = {
            Color.RED, Color.BLUE, new Color(0, 150, 0),
            Color.ORANGE, Color.MAGENTA, Color.CYAN
        };
        public static void plot(List<Point> pts, Point query, List<Point> neighbors, String predicted, String outPath) throws IOException {
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, W, H);
            double rawMin = Double.POSITIVE_INFINITY;
            double rawMax = Double.NEGATIVE_INFINITY;
            for (Point p : pts) {
                rawMin = Math.min(rawMin, Math.min(p.getX(), p.getY()));
                rawMax = Math.max(rawMax, Math.max(p.getX(), p.getY()));
            }
            if (query != null) {
                rawMin = Math.min(rawMin, Math.min(query.getX(), query.getY()));
                rawMax = Math.max(rawMax, Math.max(query.getX(), query.getY()));
            }
            double pad = Math.max(0.5, (rawMax - rawMin) * 0.05);
            double min = Math.floor(rawMin - pad);
            double max = Math.ceil(rawMax + pad);
            if (rawMin >= 0 && min < 0) {
                min = 0;
            }
            double range = max - min;
            int pw = W - 2 * M, ph = H - 2 * M;
            double scale = Math.min(pw, ph) / range;
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            for (int i = 0; i <= 10; i++) {
                double val = min + range * i / 10.0;
                int off = (int) Math.round((val - min) * scale);
                int gx = M + off;
                int gy = M + ph - off;
                g.setColor(new Color(0xE0, 0xE0, 0xE0));
                g.drawLine(gx, M, gx, M + ph);
                g.drawLine(M, gy, M + pw, gy);
                g.setColor(Color.BLACK);
                String tick = String.format(Locale.ROOT, "%.1f", val);
                g.drawString(tick, gx - 12, M + ph + 18);
                g.drawString(tick, M - 38, gy + 4);
            }
            g.setColor(Color.BLACK);
            g.drawRect(M, M, pw, ph);
            Map<String, Color> colors = new LinkedHashMap<>();
            int ci = 0;
            for (Point p : pts) {
                if (p.getLabel() != null && !colors.containsKey(p.getLabel())) {
                    colors.put(p.getLabel(), PALETTE[ci++ % PALETTE.length]);
                }
            }
            int qx = M + (int) Math.round((query.getX() - min) * scale);
            int qy = M + ph - (int) Math.round((query.getY() - min) * scale);
            g.setColor(new Color(0x90, 0x90, 0x90));
            for (Point p : neighbors) {
                int px = M + (int) Math.round((p.getX() - min) * scale);
                int py = M + ph - (int) Math.round((p.getY() - min) * scale);
                g.drawLine(qx, qy, px, py);
            }
            int r = 6;
            for (Point p : pts) {
                int sx = M + (int) Math.round((p.getX() - min) * scale);
                int sy = M + ph - (int) Math.round((p.getY() - min) * scale);
                g.setColor(colors.getOrDefault(p.getLabel(), Color.GRAY));
                g.fillOval(sx - r, sy - r, 2 * r, 2 * r);
                g.setColor(Color.BLACK);
                g.drawOval(sx - r, sy - r, 2 * r, 2 * r);
            }
            g.setStroke(new BasicStroke(1.5f));
            g.setColor(new Color(0x50, 0x50, 0x50));
            for (Point p : neighbors) {
                int sx = M + (int) Math.round((p.getX() - min) * scale);
                int sy = M + ph - (int) Math.round((p.getY() - min) * scale);
                g.drawOval(sx - 10, sy - 10, 20, 20);
            }
            int half = 8;
            g.setColor(colors.getOrDefault(predicted, Color.GRAY));
            g.fillRect(qx - half, qy - half, 2 * half, 2 * half);
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(3f));
            g.drawRect(qx - half, qy - half, 2 * half, 2 * half);
            int lx = M;
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            for (Map.Entry<String, Color> e : colors.entrySet()) {
                g.setColor(e.getValue());
                g.fillOval(lx, 22, 14, 14);
                g.setColor(Color.BLACK);
                g.drawOval(lx, 22, 14, 14);
                g.drawString("класс " + e.getKey(), lx + 20, 35);
                lx += 110;
            }
            g.setColor(colors.getOrDefault(predicted, Color.GRAY));
            g.fillRect(lx, 22, 14, 14);
            g.setColor(Color.BLACK);
            g.drawRect(lx, 22, 14, 14);
            g.drawString("новая точка " + predicted, lx + 20, 35);
            g.dispose();
            ImageIO.write(img, "png", new File(outPath));
        }
    }

    private static List<Point> buildTrainingData() {
        List<Point> training = new ArrayList<>();
        training.add(new Point(0.8, 1.3, "A"));
        training.add(new Point(2.1, 1.5, "A"));
        training.add(new Point(1.5, 2.0, "A"));
        training.add(new Point(2.6, 2.5, "A"));
        training.add(new Point(1.2, 3.3, "A"));
        training.add(new Point(7.0, 7.0, "B"));
        training.add(new Point(8.0, 7.5, "B"));
        training.add(new Point(7.5, 8.0, "B"));
        training.add(new Point(8.0, 6.5, "B"));
        training.add(new Point(6.5, 8.2, "B"));
        training.add(new Point(8.0, 2.0, "C"));
        training.add(new Point(8.5, 2.5, "C"));
        training.add(new Point(9.0, 3.0, "C"));
        training.add(new Point(7.5, 3.5, "C"));
        training.add(new Point(8.2, 1.5, "C"));
        return training;
    }

    private static double parseCoordinate(String s, String name) {
        try {
            double v = Double.parseDouble(s);
            if (!Double.isFinite(v)) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            System.err.println("Некорректная координата " + name + ": " + s);
            System.exit(1);
            return 0;
        }
    }

    private static int parseK(String s, int size) {
        try {
            int k = Integer.parseInt(s);
            if (k < 1 || k > size) throw new NumberFormatException();
            return k;
        } catch (NumberFormatException e) {
            System.err.println("Некорректное k: " + s + " (допустимо 1.." + size + ")");
            System.exit(1);
            return 1;
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.ROOT);
        System.setProperty("java.awt.headless", "true");
        if (args.length == 1 || args.length > 3) {
            System.err.println("Использование: App <x> <y> [k]");
            System.err.println("Или запустите без аргументов и введите x y с клавиатуры.");
            System.exit(1);
        }
        List<Point> training = buildTrainingData();
        double x, y;
        int k = 3;
        if (args.length >= 2) {
            x = parseCoordinate(args[0], "x");
            y = parseCoordinate(args[1], "y");
            if (args.length == 3) {
                k = parseK(args[2], training.size());
            }
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.print("Введите координаты новой точки (x y): ");
            if (!sc.hasNext()) {
                System.err.println("Ввод не получен. Используйте: ./gradlew run --args=\"x y\"");
                System.exit(1);
            }
            x = parseCoordinate(sc.next(), "x");
            if (!sc.hasNext()) {
                System.err.println("Ожидались два числа: x и y");
                System.exit(1);
            }
            y = parseCoordinate(sc.next(), "y");
        }
        KnnClassifier knn = new KnnClassifier(k, training);
        Point query = new Point(x, y);
        List<Point> neighbors = knn.nearest(query);
        String predicted = knn.classify(query);
        System.out.println("Обучающих точек: " + training.size());
        System.out.println("k = " + k);
        System.out.println("Точка запроса: " + query);
        System.out.println(k + " ближайших соседей:");
        for (Point p : neighbors) {
            System.out.printf(Locale.ROOT, "  %s  расстояние = %.3f%n", p, query.distanceTo(p));
        }
        System.out.println("Предсказанный класс: " + predicted);
        String path = "knn.png";
        GraphPlotter.plot(training, query, neighbors, predicted, path);
        System.out.println("График сохранён: " + new File(path).getAbsolutePath());
    }
}