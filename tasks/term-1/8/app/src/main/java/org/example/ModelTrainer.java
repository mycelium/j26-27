package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;

import java.io.File;

public class ModelTrainer {

    private static final int BATCH_SIZE = 64;
    private static final int SEED = 42;

    public static void train(int epochs, String modelPath)
            throws Exception {

        if (epochs <= 0) {
            throw new IllegalArgumentException(
                    "Epoch count must be positive");
        }

        System.out.println("Loading MNIST dataset...");

        DataSetIterator trainData =
                new MnistDataSetIterator(BATCH_SIZE, true, SEED);

        DataSetIterator testData =
                new MnistDataSetIterator(BATCH_SIZE, false, SEED);

        MultiLayerNetwork model = DigitCNN.create();

        model.setListeners(new ScoreIterationListener(100));

        System.out.println(model.summary());

        long totalStart = System.nanoTime();

        for (int epoch = 1; epoch <= epochs; epoch++) {

            long start = System.nanoTime();

            System.out.printf(
                    "%nEpoch %d/%d%n", epoch, epochs);

            trainData.reset();
            model.fit(trainData);

            double seconds =
                    (System.nanoTime() - start) / 1e9;

            System.out.printf(
                    "Epoch completed in %.2f seconds%n", seconds);
        }

        double totalSeconds =
                (System.nanoTime() - totalStart) / 1e9;

        System.out.printf(
                "%nTotal training time: %.2f seconds%n",
                totalSeconds);

        System.out.println("Evaluating model...");

        testData.reset();

        Evaluation evaluation = model.evaluate(testData);

        System.out.println(evaluation.stats());

        System.out.printf(
                "Accuracy: %.2f%%%n",
                evaluation.accuracy() * 100);

        System.out.printf(
                "Precision: %.4f%n", evaluation.precision());

        System.out.printf(
                "Recall: %.4f%n", evaluation.recall());

        System.out.printf(
                "F1-score: %.4f%n", evaluation.f1());

        ModelSerializer.writeModel(
                model, new File(modelPath), true);

        System.out.println(
                "Model saved to: " + modelPath);
    }
}