package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;

final class MnistData {
  private static final Path DIRECTORY = Path.of("build", "mnist");
  private static final URI SOURCE = URI.create("https://storage.googleapis.com/cvdf-datasets/mnist/");

  static MnistDataSetIterator open(boolean training, int batchSize, int seed) throws IOException {
    String split = training ? "train" : "t10k";
    int count = training ? 60_000 : 10_000;
    Files.createDirectories(DIRECTORY);
    download(split + "-images-idx3-ubyte", 16 + count * DigitImage.SIZE * DigitImage.SIZE);
    download(split + "-labels-idx1-ubyte", 8 + count);

    // Перемешиваем только обучающую выборку, яркость пикселей сохраняем в диапазоне [0, 1]
    return new MnistDataSetIterator(batchSize, count, false, training, training, seed, DIRECTORY.toFile());
  }

  private static void download(String name, int expectedBytes) throws IOException {
    Path file = DIRECTORY.resolve(name);
    if (Files.isRegularFile(file) && Files.size(file) == expectedBytes) {
      return;
    }

    System.out.println("Загрузка " + name);
    var connection = SOURCE.resolve(name + ".gz").toURL().openConnection();
    connection.setConnectTimeout(15_000);
    connection.setReadTimeout(60_000);
    Path temporary = Files.createTempFile(DIRECTORY, name, ".part");
    try {
      try (var input = connection.getInputStream(); var data = new GZIPInputStream(input)) {
        long bytes = Files.copy(data, temporary, StandardCopyOption.REPLACE_EXISTING);
        if (bytes != expectedBytes) {
          throw new IOException("Неверный размер файла " + name);
        }
      }
      Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }
}
