package org.example;

import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.factory.Nd4j;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

class Mnist {
    private final byte[] images;
    private final byte[] labels;

    Mnist(String name) throws IOException {
        try (DataInputStream pixels = open(name + "-images-idx3-ubyte.gz");
             DataInputStream digits = open(name + "-labels-idx1-ubyte.gz")) {
            if (pixels.readInt() != 2051 || digits.readInt() != 2049) {
                throw new IOException("Invalid MNIST files");
            }
            int count = pixels.readInt();
            if (count != digits.readInt() || pixels.readInt() != 28 || pixels.readInt() != 28) {
                throw new IOException("Invalid MNIST dimensions");
            }
            images = new byte[count * 784];
            labels = new byte[count];
            pixels.readFully(images);
            digits.readFully(labels);
        }
    }

    private static DataInputStream open(String file) throws IOException {
        return new DataInputStream(new GZIPInputStream(Files.newInputStream(Path.of("data", file))));
    }

    int size() {
        return labels.length;
    }

    DataSet batch(int start, int batchSize) {
        int count = Math.min(batchSize, size() - start);
        float[] pixels = new float[count * 784];
        float[] answers = new float[count * 10];
        for (int i = 0; i < count; i++) {
            int index = start + i;
            for (int j = 0; j < 784; j++) {
                pixels[i * 784 + j] = (images[index * 784 + j] & 255) / 255f;
            }
            answers[i * 10 + labels[index]] = 1;
        }
        return new DataSet(Nd4j.create(pixels).reshape(count, 1, 28, 28),
                Nd4j.create(answers).reshape(count, 10));
    }
}
