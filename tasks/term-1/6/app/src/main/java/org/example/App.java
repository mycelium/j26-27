
package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class App {

    record Point(double x, double y, String label) {
        Point {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException(
                        "Координаты точки должны быть конечными числами"
                );
            }

            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException(
                        "Класс точки не может быть пустым"
                );
            }
        }
    }

    static List<Point> createDataset() {
        return List.of(
                new Point(1.0, 1.5, "RED"),
                new Point(1.5, 2.0, "RED"),
                new Point(2.0, 1.0, "RED"),
                new Point(2.0, 2.5, "RED"),
                new Point(2.5, 1.5, "RED"),
                new Point(2.5, 2.5, "RED"),

                new Point(6.5, 1.0, "GREEN"),
                new Point(7.0, 2.0, "GREEN"),
                new Point(7.5, 1.5, "GREEN"),
                new Point(8.0, 2.5, "GREEN"),
                new Point(8.0, 1.0, "GREEN"),
                new Point(7.0, 3.0, "GREEN"),

                new Point(4.0, 6.5, "BLUE"),
                new Point(4.5, 7.5, "BLUE"),
                new Point(5.0, 6.0, "BLUE"),
                new Point(5.5, 7.0, "BLUE"),
                new Point(6.0, 8.0, "BLUE"),
                new Point(5.0, 8.0, "BLUE")
        );
    }

    static double distance(Point first, Point second) {
        double dx = first.x() - second.x();
        double dy = first.y() - second.y();

        return Math.sqrt(dx * dx + dy * dy);
    }


    static String classify(List<Point> dataset, double x, double y, int k) {
        if (dataset == null || dataset.isEmpty()) {
            throw new IllegalArgumentException("Обучающая выборка пуста");
        }

        List<Point> trainingData = List.copyOf(dataset);

        Point target = new Point(x, y, "INPUT");

        if (k < 1 || k > trainingData.size()) {
            throw new IllegalArgumentException(
                    "Количество соседей должно быть от 1 до размера выборки"
            );
        }

        List<Point> nearest = trainingData.stream()
                .sorted(Comparator.comparingDouble(
                        point -> distance(target, point)
                ))
                .limit(k)
                .toList();

        Map<String, Integer> votes = new HashMap<>();
        Map<String, Double> distances = new HashMap<>();

        for (Point point : nearest) {
            String label = point.label();

            votes.put(label, votes.getOrDefault(label, 0) + 1);
            distances.put(
                    label,
                    distances.getOrDefault(label, 0.0)
                            + distance(target, point)
            );
        }

        return votes.keySet().stream()
                .min((first, second) -> {
                    int voteComparison = Integer.compare(
                            votes.get(second),
                            votes.get(first)
                    );

                    if (voteComparison != 0) {
                        return voteComparison;
                    }

                    int distanceComparison = Double.compare(
                            distances.get(first),
                            distances.get(second)
                    );

                    if (distanceComparison != 0) {
                        return distanceComparison;
                    }

                    return first.compareTo(second);
                })
                .orElseThrow();
    }

    private static Color getClassColor(String label) {
        return switch (label) {
            case "RED" -> Color.RED;
            case "GREEN" -> new Color(0, 160, 0);
            case "BLUE" -> Color.BLUE;
            default -> Color.GRAY;
        };
    }

    static void createGraph(
            List<Point> dataset,
            Point target,
            String filename
    ) throws IOException {

        int width = 900;
        int height = 700;

        int left = 80;
        int right = 40;
        int top = 50;
        int bottom = 80;

        BufferedImage image = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = image.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        double minX = Math.min(0, target.x());
        double maxX = Math.max(10, target.x());
        double minY = Math.min(0, target.y());
        double maxY = Math.max(10, target.y());

        for (Point point : dataset) {
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minY = Math.min(minY, point.y());
            maxY = Math.max(maxY, point.y());
        }

        minX -= 0.5;
        maxX += 0.5;
        minY -= 0.5;
        maxY += 0.5;

        final double xMin = minX;
        final double xMax = maxX;
        final double yMin = minY;
        final double yMax = maxY;

        java.util.function.Function<Point, java.awt.Point> transform =
                point -> new java.awt.Point(
                        left + (int) ((point.x() - xMin)
                                / (xMax - xMin) * (width - left - right)),
                        height - bottom - (int) ((point.y() - yMin)
                                / (yMax - yMin) * (height - top - bottom))
                );

        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 22));
        g.drawString("K-Nearest Neighbors Classification", 210, 30);

        g.setFont(new Font("Arial", Font.PLAIN, 12));

        for (int i = 0; i <= 10; i++) {
            int x = left + i * (width - left - right) / 10;
            int y = top + i * (height - top - bottom) / 10;

            g.setColor(new Color(225, 225, 225));
            g.drawLine(x, top, x, height - bottom);
            g.drawLine(left, y, width - right, y);
        }

        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2));
        g.drawLine(left, top, left, height - bottom);
        g.drawLine(left, height - bottom, width - right, height - bottom);

        g.drawString("X", width / 2, height - 25);
        g.drawString("Y", 30, height / 2);

        for (Point point : dataset) {
            java.awt.Point position = transform.apply(point);

            g.setColor(getClassColor(point.label()));
            g.fillOval(position.x - 7, position.y - 7, 14, 14);
        }

        java.awt.Point targetPosition = transform.apply(target);

        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(3));
        g.drawOval(
                targetPosition.x - 12,
                targetPosition.y - 12,
                24,
                24
        );

        int legendX = width - 190;
        int legendY = 80;

        g.setFont(new Font("Arial", Font.PLAIN, 15));

        String[] classes = {"RED", "GREEN", "BLUE"};

        for (int i = 0; i < classes.length; i++) {
            g.setColor(getClassColor(classes[i]));
            g.fillOval(legendX, legendY + i * 30, 14, 14);

            g.setColor(Color.BLACK);
            g.drawString(classes[i], legendX + 25, legendY + 13 + i * 30);
        }

        g.setColor(Color.BLACK);
        g.drawOval(legendX, legendY + 90, 14, 14);
        g.drawString("New point", legendX + 25, legendY + 103);

        g.dispose();

        ImageIO.write(image, "png", new File(filename));
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            System.out.println(
                    "Использование: ./gradlew :app:run --args=\"x y [k]\""
            );
            return;
        }

        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);
        int k = args.length == 3 ? Integer.parseInt(args[2]) : 3;

        List<Point> dataset = createDataset();

        // Новая точка без заранее известного класса.
        String result = classify(dataset, x, y, k);

        Point target = new Point(x, y, result);

        System.out.println("Новая точка: (" + x + ", " + y + ")");
        System.out.println("Количество соседей k: " + k);
        System.out.println("Предсказанный класс: " + result);

        createGraph(
                dataset,
                target,
                "knn_points.png"
        );

        System.out.println("График сохранен в knn_points.png");
    }
}
