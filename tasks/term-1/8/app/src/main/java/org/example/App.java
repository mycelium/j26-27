package org.example;

import java.io.IOException;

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
                default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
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

    private static void printUsage() {
        System.err.println("Usage: train [epochs] | evaluate");
    }
}
