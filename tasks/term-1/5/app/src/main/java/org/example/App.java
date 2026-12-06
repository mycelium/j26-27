package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
    public static void main(String[] args) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Path.of("dataset/IMDB Dataset.csv"))) {
            reader.readLine();

            String line;
            while ((line = reader.readLine()) != null) {
                String review = line.substring(0, line.lastIndexOf(','));
                if (review.startsWith("\"")) {
                    review = review.substring(1, review.length() - 1).replace("\"\"", "\"");
                }
                review = review.replace("<br />", " ");

                System.out.println(review);
            }
        }
    }
}
