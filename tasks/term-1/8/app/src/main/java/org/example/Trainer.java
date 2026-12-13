package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;


public final class Trainer {

    private static final long SEED = 123;

    private Trainer() {
    }

    public static void train(int epochs, int batchSize, Path modelPath) throws IOException {

        DataSetIterator trainData = new MnistDataSetIterator(batchSize, true, (int) SEED);
        DataSetIterator testData = new MnistDataSetIterator(batchSize, false, (int) SEED);

        MultiLayerNetwork net = MnistCnn.build(SEED);
        net.setListeners(new ScoreIterationListener(100));
        System.out.println(net.summary());

        long start = System.currentTimeMillis();
        for (int epoch = 1; epoch <= epochs; epoch++) {
            trainData.reset();
            net.fit(trainData);

            testData.reset();
            Evaluation eval = net.evaluate(testData);
            System.out.printf("Эпоха %d/%d: accuracy на тесте = %.4f (%.1f%%)%n",
                    epoch, epochs, eval.accuracy(), eval.accuracy() * 100);
        }
        double seconds = (System.currentTimeMillis() - start) / 1000.0;

        testData.reset();
        Evaluation finalEval = net.evaluate(testData);
        String report = finalEval.stats();
        System.out.println(report);
        System.out.printf("Итоговая точность: %.2f%%  (время обучения: %.0f с)%n",
                finalEval.accuracy() * 100, seconds);

        Path dir = modelPath.toAbsolutePath().getParent();
        if (dir != null) {
            Files.createDirectories(dir);
        }
        ModelSerializer.writeModel(net, modelPath.toFile(), true);
        Files.writeString(dir.resolve("metrics.txt"),
                String.format("accuracy=%.4f epochs=%d batch=%d%n%n%s", finalEval.accuracy(), epochs, batchSize, report));
        System.out.println("Модель сохранена: " + modelPath.toAbsolutePath());
    }
}
