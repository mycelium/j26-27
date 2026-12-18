package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class App {

    static List<Point> loadPoints(Path file) throws IOException {
        List<Point> points = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank()) continue;
            String[] parts = line.split(",");
            points.add(new Point(
                    Double.parseDouble(parts[0].trim()),
                    Double.parseDouble(parts[1].trim()),
                    parts[2].trim()));
        }
        return points;
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("Использование: app <x> <y> <k>");
            System.exit(1);
        }
        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);
        int k = Integer.parseInt(args[2]);

        List<Point> points = loadPoints(Path.of("points.csv"));
        KnnClassifier knn = new KnnClassifier(points);
        System.out.println("Класс: " + knn.classify(x, y, k));

        Chart.draw(points, knn, x, y, k, Path.of("plot.png"));
        System.out.println("График сохранён в plot.png");
    }
}