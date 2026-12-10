package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import org.example.KnnClassifier.LabeledPoint;
import org.example.KnnClassifier.Point;

public class App {
    private static final List<LabeledPoint> TRAINING = List.of(
            sample(-4, 2, "A"), sample(-3, 5, "A"), sample(-3, 3, "A"),
            sample(-2, 4, "A"), sample(-1, 3, "A"), sample(-2, 2, "A"),
            sample(2, 3, "B"), sample(3, 4, "B"), sample(4, 4, "B"),
            sample(5, 3, "B"), sample(3, 2, "B"), sample(4, 1, "B"),
            sample(-2, -3, "C"), sample(-1, -2, "C"), sample(0, -4, "C"),
            sample(0, -2, "C"), sample(1, -3, "C"), sample(2, -2, "C")
    );

    public static void main(String[] args) {
        try {
            Point query;
            if (args.length == 0) {
                query = readPoint();
            } else if (args.length == 1 && args[0].equals("--demo")) {
                query = new Point(2.4, 1.8);
            } else if (args.length >= 2 && args.length <= 4) {
                query = parsePoint(args[0], args[1]);
            } else {
                throw new IllegalArgumentException("Usage: App [x y [k [plot.png]]] | --demo");
            }
            int k = args.length >= 3 ? Integer.parseInt(args[2]) : 3;
            Path output = Path.of(args.length == 4 ? args[3] : "knn.png");
            String label = new KnnClassifier(TRAINING, k).classify(query);
            PointPlot.write(TRAINING, query, label, k, output);
            System.out.printf("Predicted class: %s%nPlot saved to: %s%n", label, output.toAbsolutePath());
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        } catch (IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static Point readPoint() throws IOException {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        while (true) {
            System.out.println("Enter x and y separated by a space (e.g. 4.5 3.5):");
            String line = input.readLine();
            if (line == null) {
                throw new IllegalArgumentException("No coordinates were entered.");
            }
            String[] coordinates = line.strip().split("\\s+");
            if (coordinates.length == 2) {
                try {
                    return parsePoint(coordinates[0], coordinates[1]);
                } catch (IllegalArgumentException ignored) {
                    // При интерактивном вводе можно исправить строку и повторить запрос.
                }
            }
            System.err.println("Enter two finite numbers for x and y.");
        }
    }

    private static Point parsePoint(String x, String y) {
        return new Point(Double.parseDouble(x), Double.parseDouble(y));
    }

    private static LabeledPoint sample(double x, double y, String label) {
        return new LabeledPoint(new Point(x, y), label);
    }
}
