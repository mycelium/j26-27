package org.example;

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
            double dx = x - o.x, dy = y - o.y;
            return Math.sqrt(dx * dx + dy * dy);
        }
        @Override
        public String toString() {
            return String.format("(%.2f; %.2f)%s", x, y, label == null ? "" : " [" + label + "]");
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
        public String classify(Point query) {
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
            Map<String, Integer> votes = new HashMap<>();
            for (Point p : heap) votes.merge(p.getLabel(), 1, Integer::sum);
            return votes.entrySet().stream().max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).thenComparing(Map.Entry::getKey)).map(Map.Entry::getKey).orElseThrow();
        }
    }

    public static class GraphPlotter {
        private static final int W = 800, H = 800, M = 60;
        private static final Color[] PALETTE = {
            Color.RED, Color.BLUE, new Color(0, 150, 0),
            Color.ORANGE, Color.MAGENTA, Color.CYAN
        };
        public static void plot(List<Point> pts, Point query, String label, String outPath) throws IOException {
            BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, W, H);
            double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
            for (Point p : pts) {
                minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
            }
            if (query != null) {
                minX = Math.min(minX, query.getX()); maxX = Math.max(maxX, query.getX());
                minY = Math.min(minY, query.getY()); maxY = Math.max(maxY, query.getY());
            }
            double padX = Math.max(0.5, (maxX - minX) * 0.1);
            double padY = Math.max(0.5, (maxY - minY) * 0.1);
            minX -= padX; maxX += padX; minY -= padY; maxY += padY;
            int pw = W - 2 * M, ph = H - 2 * M;
            g.setColor(Color.BLACK);
            g.drawRect(M, M, pw, ph);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(String.format("x: %.1f..%.1f", minX, maxX), M, H - M / 3);
            g.drawString(String.format("y: %.1f..%.1f", minY, maxY), M, M - 12);
            Map<String, Color> colors = new HashMap<>();
            int ci = 0;
            for (Point p : pts) {
                if (p.getLabel() != null && !colors.containsKey(p.getLabel())) {
                    colors.put(p.getLabel(), PALETTE[ci++ % PALETTE.length]);
                }
            }
            int r = 6;
            for (Point p : pts) {
                int sx = M + (int) ((p.getX() - minX) / (maxX - minX) * pw);
                int sy = M + ph - (int) ((p.getY() - minY) / (maxY - minY) * ph);
                g.setColor(colors.getOrDefault(p.getLabel(), Color.GRAY));
                g.fillOval(sx - r, sy - r, 2 * r, 2 * r);
                g.setColor(Color.BLACK);
                g.drawOval(sx - r, sy - r, 2 * r, 2 * r);
            }
            if (query != null) {
                int sx = M + (int) ((query.getX() - minX) / (maxX - minX) * pw);
                int sy = M + ph - (int) ((query.getY() - minY) / (maxY - minY) * ph);
                int rr = 10;
                g.setStroke(new BasicStroke(2.5f));
                g.setColor(Color.BLACK);
                g.drawOval(sx - rr, sy - rr, 2 * rr, 2 * rr);
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                if (label != null) g.drawString(" -> " + label, sx + rr + 4, sy + 6);
            }
            int ly = M + 20;
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            for (Map.Entry<String, Color> e : colors.entrySet()) {
                g.setColor(e.getValue());
                g.fillOval(W - M - 130, ly - 12, 12, 12);
                g.setColor(Color.BLACK);
                g.drawString("класс " + e.getKey(), W - M - 110, ly);
                ly += 22;
            }
            g.dispose();
            ImageIO.write(img, "png", new File(outPath));
        }
    }

    public static void main(String[] args) throws Exception {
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
        int k = 3;
        KnnClassifier knn = new KnnClassifier(k, training);
        Point query = new Point(2.3, 6.5);
        String predicted = knn.classify(query);
        System.out.println("Обучающих точек: " + training.size());
        System.out.println("k = " + k);
        System.out.println("Запрос: " + query);
        System.out.println("Предсказанный класс: " + predicted);
        String path = "knn.png";
        GraphPlotter.plot(training, query, predicted, path);
        System.out.println("График сохранён: " + path);
    }
}