package org.example;

public class App {

    private static final String MODEL_PATH =
            "mnist-model.zip";

    public static void main(String[] args) throws Exception {

        if (args.length == 0) {
            printHelp();
            return;
        }

        switch (args[0]) {

            case "train" -> {

                if (args.length > 2) {
                    printHelp();
                    return;
                }

                int epochs = args.length == 2
                        ? Integer.parseInt(args[1])
                        : 3;

                ModelTrainer.train(epochs, MODEL_PATH);
            }

            case "predict" -> {

                if (args.length != 2) {
                    printHelp();
                    return;
                }

                DigitRecognizer.recognize(
                        MODEL_PATH, args[1]);
            }

            default -> printHelp();
        }
    }

    private static void printHelp() {

        System.out.println("MNIST digit recognition");

        System.out.println(
                "train [epochs] - train and save model");

        System.out.println(
                "predict <image> - recognize a digit");
    }
}