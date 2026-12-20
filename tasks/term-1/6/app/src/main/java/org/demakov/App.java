package org.demakov;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.demakov.classification.KnnClassifier;
import org.demakov.model.LabeledPoint;
import org.demakov.model.Point;
import org.demakov.plot.PointPlotter;

public class App {
    public static void main(String[] args) throws IOException {
        run(args, Path.of("points.png"));
    }

    static void run(String[] args, Path output) throws IOException {
        Point query = readQuery(args);
        List<LabeledPoint> dataset = demoDataset();
        int k = args.length == 3 ? Integer.parseInt(args[2]) : 3;
        KnnClassifier classifier = new KnnClassifier(dataset, k);
        String predictedLabel = classifier.predict(query);

        System.out.println(predictedLabel);
        new PointPlotter().save(dataset, new LabeledPoint(query, predictedLabel), output);
    }

    static Point readQuery(String[] args) {
        if (args.length < 2 || args.length > 3) {
            throw new IllegalArgumentException("Использование: x y [k]");
        }
        return new Point(Double.parseDouble(args[0]), Double.parseDouble(args[1]));
    }

    static List<LabeledPoint> demoDataset() {
        return List.of(
                new LabeledPoint(new Point(1, 1), "A"),
                new LabeledPoint(new Point(2, 1), "A"),
                new LabeledPoint(new Point(7, 1), "B"),
                new LabeledPoint(new Point(8, 2), "B"),
                new LabeledPoint(new Point(4, 7), "C"),
                new LabeledPoint(new Point(5, 8), "C"));
    }
}
