package org.example;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;

public class MnistFiles {
    public static void prepare(File directory) throws IOException {
        Files.createDirectories(directory.toPath());
        String[] names = {"train-images-idx3-ubyte", "train-labels-idx1-ubyte",
                "t10k-images-idx3-ubyte", "t10k-labels-idx1-ubyte"};
        long[] sizes = {47040016, 60008, 7840016, 10008};

        for (int i = 0; i < names.length; i++) {
            Path file = directory.toPath().resolve(names[i]);
            if (Files.isRegularFile(file) && Files.size(file) == sizes[i]) {
                continue;
            }
            System.out.println("Скачивание " + names[i] + ".gz");
            String url = "https://storage.googleapis.com/cvdf-datasets/mnist/" + names[i] + ".gz";
            URLConnection connection = URI.create(url).toURL().openConnection();
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(60000);
            Path temp = directory.toPath().resolve(names[i] + ".part");
            try {
                try (GZIPInputStream input = new GZIPInputStream(connection.getInputStream())) {
                    Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
                }
                if (Files.size(temp) != sizes[i]) {
                    throw new IOException("Неверный размер файла MNIST: " + names[i]);
                }
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }
}
