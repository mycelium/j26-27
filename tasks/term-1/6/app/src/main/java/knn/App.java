package knn;

import java.io.IOException;
import java.nio.file.Path;

public class App {
    public static void main(String[] args) {
        boolean showPlot = false;
        Path plotPath = Path.of("artifacts", "knn-results.png");
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--show" -> showPlot = true;
                case "--plot" -> {
                    if (++i >= args.length) {
                        throw new IllegalArgumentException("Missing path after --plot.");
                    }
                    plotPath = Path.of(args[i]);
                }
                default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
            }
        }

        int classCount = 4;
        int trainingSamplesPerClass = 150;
        int testSamplesPerClass = 100;
        int k = 7;
        double centerRadius = 8.0;
        double standardDeviation = 2.5;

        LabeledPoint[] trainingData = DatasetGenerator.generate(
                classCount,
                trainingSamplesPerClass,
                centerRadius,
                standardDeviation,
                42L
        );

        KnnClassifier classifier = new KnnClassifier(
                trainingData,
                k,
                DistanceMetric.L2
        );

        LabeledPoint[] testData = DatasetGenerator.generate(
                classCount,
                testSamplesPerClass,
                centerRadius,
                standardDeviation,
                123L
        );

        int correctPredictions = 0;

        for (LabeledPoint testPoint : testData) {
            int predictedClass = classifier.predict(testPoint.getPoint());

            if (predictedClass == testPoint.getClassId()) {
                correctPredictions++;
            }
        }

        double accuracy = (double) correctPredictions / testData.length;

        System.out.println("Training points: " + trainingData.length);
        System.out.println("Test points: " + testData.length);
        System.out.println("Correct predictions: " + correctPredictions);
        System.out.printf("Accuracy: %.2f%%%n", accuracy * 100);

        try {
            Plotter.saveResults(trainingData, testData, classifier, plotPath);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save plot: " + plotPath, exception);
        }
        System.out.println("Plot: " + plotPath);
        if (showPlot) {
            Plotter.showResults(trainingData, testData, classifier);
        }
    }
}
