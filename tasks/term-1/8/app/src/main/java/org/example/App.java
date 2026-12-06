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
                throw new IllegalArgumentException("Choose a command.");
            }
            switch (args[0]) {
                case "train" -> {
                    if (args.length > 2) {
                        throw new IllegalArgumentException("Train accepts only the number of epochs.");
                    }
                    MnistModel.train(args.length == 2 ? parseEpochs(args[1]) : DEFAULT_EPOCHS);
                }
                case "evaluate" -> {
                    if (args.length != 1) {
                        throw new IllegalArgumentException("Evaluate takes no arguments.");
                    }
                    MnistModel.evaluate();
                }
                case "predict" -> {
                    if (args.length != 2) {
                        throw new IllegalArgumentException("Predict requires one image path.");
                    }
                    System.out.println("Predicted digit: " + MnistModel.predict(Path.of(args[1])));
                }
                default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
            }
        } catch (IllegalArgumentException exception) {
            System.err.println("Error: " + exception.getMessage());
            printUsage();
            System.exit(2);
        } catch (IOException exception) {
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static int parseEpochs(String value) {
        try {
            int epochs = Integer.parseInt(value);
            if (epochs > 0) {
                return epochs;
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("The number of epochs must be a positive integer.", exception);
        }
        throw new IllegalArgumentException("The number of epochs must be a positive integer.");
    }

    private static void printUsage() {
        System.out.println("Commands:");
        System.out.println("  train [epochs]     Train on MNIST and save mnist-model.zip (default: 3 epochs).");
        System.out.println("  evaluate           Check the saved model on the MNIST test set.");
        System.out.println("  predict <image>    Predict the digit in a PNG or JPEG file.");
    }
}
