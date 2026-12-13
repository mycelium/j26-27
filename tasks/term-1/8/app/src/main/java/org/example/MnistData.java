package org.example;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;

final class MnistData {
    private static final Path DIRECTORY = Path.of("build", "mnist");
    private static final String MIRROR = "https://storage.googleapis.com/cvdf-datasets/mnist/";

    static MnistDataSetIterator open(int batchSize, boolean training, int seed) throws IOException {
        Files.createDirectories(DIRECTORY);
        int examples = training ? 60_000 : 10_000;
        String split = training ? "train" : "t10k";
        download(split + "-images-idx3-ubyte", 16 + (long) examples * DigitImage.SIZE * DigitImage.SIZE);
        download(split + "-labels-idx1-ubyte", 8 + examples);
        return new MnistDataSetIterator(batchSize, examples, false, training, training, seed, DIRECTORY.toFile());
    }

    private static void download(String name, long size) throws IOException {
        Path file = DIRECTORY.resolve(name);
        if (Files.isRegularFile(file) && Files.size(file) == size) {
            return;
        }

        System.out.println("Downloading MNIST: " + name);
        Path temporary = Files.createTempFile(DIRECTORY, name, ".part");
        try {
            var connection = URI.create(MIRROR + name + ".gz").toURL().openConnection();
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(30_000);
            try (var source = connection.getInputStream(); var data = new GZIPInputStream(source)) {
                if (Files.copy(data, temporary, StandardCopyOption.REPLACE_EXISTING) != size) {
                    throw new IOException("Invalid MNIST file size for " + name);
                }
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
