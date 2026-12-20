package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
  private static final int DEFAULT_EPOCHS = 5;
  private static final String USAGE = "Запуск: train [эпохи] | evaluate | predict <изображение> | <изображение>";

  public static void main(String[] args) {
    try {
      run(args);
    } catch (IllegalArgumentException | IOException exception) {
      System.err.println(exception.getMessage());
      System.exit(1);
    }
  }

  static void run(String[] args) throws IOException {
    if (args.length == 0 || args.length > 2) {
      throw new IllegalArgumentException(USAGE);
    }

    switch (args[0]) {
      case "train" -> MnistModel.train(args.length == 1 ? DEFAULT_EPOCHS : parseEpochs(args[1]));
      case "evaluate" -> {
        if (args.length != 1) {
          throw new IllegalArgumentException(USAGE);
        }
        MnistModel.evaluate();
      }
      case "predict" -> {
        if (args.length != 2) {
          throw new IllegalArgumentException(USAGE);
        }
        predict(args[1], false);
      }
      default -> {
        if (args.length != 1) {
          throw new IllegalArgumentException(USAGE);
        }
        predict(args[0], true);
      }
    }
  }

  private static int parseEpochs(String value) {
    try {
      int epochs = Integer.parseInt(value);
      if (epochs > 0) {
        return epochs;
      }
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException("Число эпох должно быть целым");
    }
    throw new IllegalArgumentException("Число эпох должно быть положительным");
  }

  private static void predict(String file, boolean trainIfMissing) throws IOException {
    float[] pixels = DigitImage.read(Path.of(file));
    if (trainIfMissing && !Files.isRegularFile(MnistModel.FILE)) {
      MnistModel.train(DEFAULT_EPOCHS);
    }
    System.out.println("Распознанная цифра: " + MnistModel.predict(pixels));
  }
}
