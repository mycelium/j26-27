package org.example;

import java.io.IOException;
import java.nio.file.Path;

public class App {
    private static final int DEFAULT_EPOCHS = 3;

    public static void main(String[] args) {
        if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
            printUsage();
            return;
        }
        try {
            if (args.length == 0) {
                throw new IllegalArgumentException("Choose a command or provide an image path.");
            }
            switch (args[0]) {
                case "train" -> {
                    if (args.length > 2) {
                        throw new IllegalArgumentException("Expected train [epochs].");
                    }
                    int epochs = args.length == 2 ? Integer.parseInt(args[1]) : DEFAULT_EPOCHS;
                    if (epochs < 1) {
                        throw new IllegalArgumentException("The number of epochs must be positive.");
                    }
                    MnistModel.train(epochs);
                }
                case "evaluate" -> {
                    if (args.length != 1) {
                        throw new IllegalArgumentException("Expected evaluate without arguments.");
                    }
                    MnistModel.evaluate();
                }
                case "predict" -> {
                    if (args.length != 2) {
                        throw new IllegalArgumentException("Expected predict <image>.");
                    }
                    printPrediction(args[1], false);
                }
                default -> {
                    if (args.length != 1 || args[0].startsWith("-")) {
                        throw new IllegalArgumentException("Unknown command: " + args[0]);
                    }
                    printPrediction(args[0], true);
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            printUsage();
            System.exit(2);
        } catch (IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static void printPrediction(String path, boolean trainIfMissing) throws IOException {
        int digit = MnistModel.predict(Path.of(path), trainIfMissing ? DEFAULT_EPOCHS : 0);
        System.out.println("Predicted digit: " + digit);
    }

    private static void printUsage() {
        System.err.println("Usage: train [epochs] | evaluate | predict <image> | <image>");
    }
}
