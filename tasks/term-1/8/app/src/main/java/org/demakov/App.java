package org.demakov;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
    private static final Path MODEL = Path.of("mnist-model.zip");

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (args.length > 1) {
            throw new IllegalArgumentException("Использование: train | evaluate | <путь к изображению>");
        }
        if (args.length == 0) {
            DigitClassifier classifier = loadOrTrain();
            classifier.evaluate();
            System.out.println(classifier.predict(DigitImage.read(Path.of("examples/7.png"))));
            return;
        }

        switch (args[0]) {
            case "train" -> train().evaluate();
            case "evaluate" -> {
                if (!Files.isRegularFile(MODEL)) {
                    throw new IOException("Модель не найдена. Сначала запустите train.");
                }
                DigitClassifier.load(MODEL).evaluate();
            }
            default -> {
                float[] pixels = DigitImage.read(Path.of(args[0]));
                System.out.println(loadOrTrain().predict(pixels));
            }
        }
    }

    private static DigitClassifier loadOrTrain() throws IOException {
        return Files.isRegularFile(MODEL) ? DigitClassifier.load(MODEL) : train();
    }

    private static DigitClassifier train() throws IOException {
        DigitClassifier classifier = DigitClassifier.create();
        classifier.train();
        classifier.save(MODEL);
        return classifier;
    }
}
