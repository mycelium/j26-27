package org.example;

import java.util.ArrayList;
import java.util.List;

/**
 * Приложение классификации точек методом k-ближайших соседей (KNN).
 *
 * Предусловие: множество двумерных точек с метками классов.
 * Вход: точка без указания класса.
 * Выход: предсказанный класс новой точки.
 *
 * Без использования специализированных библиотек для классификации.
 * Строится график (PNG) для набора точек минимум трёх классов.
 */
public class App {

    public static void main(String[] args) {
        // ========== 1. Training set (at least 3 classes) ==========
        List<Point> trainingSet = new ArrayList<>();

        // Class A — bottom-left cluster
        trainingSet.add(new Point(1.0, 1.2, "A"));
        trainingSet.add(new Point(1.5, 1.8, "A"));
        trainingSet.add(new Point(0.8, 2.1, "A"));
        trainingSet.add(new Point(2.0, 1.0, "A"));
        trainingSet.add(new Point(1.2, 0.7, "A"));
        trainingSet.add(new Point(1.8, 2.3, "A"));

        // Class B — top-right cluster
        trainingSet.add(new Point(7.0, 7.5, "B"));
        trainingSet.add(new Point(6.5, 8.0, "B"));
        trainingSet.add(new Point(8.0, 6.8, "B"));
        trainingSet.add(new Point(7.5, 7.0, "B"));
        trainingSet.add(new Point(6.8, 7.8, "B"));
        trainingSet.add(new Point(8.2, 7.5, "B"));

        // Class C — central cluster
        trainingSet.add(new Point(4.0, 4.2, "C"));
        trainingSet.add(new Point(4.5, 3.8, "C"));
        trainingSet.add(new Point(3.7, 4.5, "C"));
        trainingSet.add(new Point(4.2, 4.0, "C"));
        trainingSet.add(new Point(3.5, 3.5, "C"));
        trainingSet.add(new Point(4.8, 4.7, "C"));

        // ========== 2. Parameter k ==========
        int k = 5;

        // ========== 3. Query point (to classify) ==========
        // You can pass coordinates via command line args: App 3.5 5.0
        Point queryPoint;
        if (args.length >= 2) {
            try {
                double qx = Double.parseDouble(args[0]);
                double qy = Double.parseDouble(args[1]);
                queryPoint = new Point(qx, qy);
            } catch (NumberFormatException e) {
                System.err.println("Invalid coordinates. Using default values.");
                queryPoint = new Point(3.5, 5.0);
            }
        } else {
            // Default query point (closer to class C)
            queryPoint = new Point(3.5, 5.0);
        }

        // ========== 4. Classification ==========
        KNNClassifier classifier = new KNNClassifier(trainingSet, k);
        String predictedClass = classifier.classify(queryPoint);
        List<Point> nearest = classifier.getNearestNeighbors(queryPoint);

        // ========== 5. Output ==========
        System.out.println("========================================");
        System.out.println("  K-Nearest Neighbors (KNN) Classifier");
        System.out.println("========================================");
        System.out.println("Training points: " + trainingSet.size());
        System.out.println("Classes: 3 (A, B, C)");
        System.out.println("k = " + k);
        System.out.println();
        System.out.println("Query point:     " + queryPoint);
        System.out.println("Predicted class: " + predictedClass);
        System.out.println();
        System.out.println("Nearest " + k + " neighbors:");
        for (int i = 0; i < nearest.size(); i++) {
            Point n = nearest.get(i);
            System.out.printf("  %d. %s  (distance = %.3f)%n",
                    i + 1, n, queryPoint.distanceTo(n));
        }
        System.out.println("========================================");

        // ========== 6. Plot ==========
        try {
            String outputImage = "knn_plot.png";
            Plotter.plot(trainingSet, queryPoint, predictedClass, nearest, outputImage);
            System.out.println("Done!");
        } catch (Exception e) {
            System.err.println("Error creating plot: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
