package knn;

import java.util.Random;

public final class DatasetGenerator {
    private DatasetGenerator() { }

    public static LabeledPoint[] generate(
            int classCount,
            int samplesPerClass,
            double centerRadius,
            double standardDeviation,
            long seed
    ) {
        if (classCount <= 0) {
            throw new IllegalArgumentException("Class count must be positive.");
        }
        if (samplesPerClass <= 0) {
            throw new IllegalArgumentException("Samples per class must be positive.");
        }
        if (!Double.isFinite(centerRadius) || centerRadius < 0) {
            throw new IllegalArgumentException("Center radius must be finite and non-negative.");
        }
        if (!Double.isFinite(standardDeviation) || standardDeviation < 0) {
            throw new IllegalArgumentException("Standard deviation must be finite and non-negative.");
        }
        int totalSamples;
        try {
            totalSamples = Math.multiplyExact(classCount, samplesPerClass);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Dataset is too large.", exception);
        }

        LabeledPoint[] dataset = new LabeledPoint[totalSamples];
        Random random = new Random(seed);
        int index = 0;

        for (int classId = 0; classId < classCount; classId++) {
            double angle = 2.0 * Math.PI * classId / classCount;
            double centerX = centerRadius * Math.cos(angle);
            double centerY = centerRadius * Math.sin(angle);

            for (int i = 0; i < samplesPerClass; i++) {
                double x = centerX + standardDeviation * random.nextGaussian();
                double y = centerY + standardDeviation * random.nextGaussian();
                dataset[index++] = new LabeledPoint(new Point(x, y), classId);
            }
        }
        return dataset;
    }
}
