package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Reads reviews from the csv file of the dataset (IMDB Dataset.csv).
//
// The first line of the file is the header: review,sentiment
// Every other line is one review: the text, then a comma, then the label.
// If the text has commas or quotes, it is written inside "..." and a quote
// inside the text is written twice (""). One review is always on one line.
public class ReviewReader {

    // Reads all the reviews of the file.
    public static List<Review> read(Path file) throws IOException {
        List<Review> reviews = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // the header, we do not need it
            line = reader.readLine();
            while (line != null) {
                if (!line.isEmpty()) {
                    reviews.add(parseLine(line, reviews.size() + 1));
                }
                line = reader.readLine();
            }
        }
        return reviews;
    }

    // Turns one line of the file into a Review. "number" is the place of the review in the dataset.
    public static Review parseLine(String line, int number) {
        // the label is after the LAST comma (the text can have commas inside)
        int lastComma = line.lastIndexOf(',');
        String text = line.substring(0, lastComma);
        String label = line.substring(lastComma + 1).trim();

        // a text inside "..." : remove the outer quotes and make "" a single "
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length() - 1);
            text = text.replace("\"\"", "\"");
        }

        return new Review(cleanText(text), label, number);
    }

    // The reviews have the html tag <br /> for a new line. CoreNLP would read it
    // as words, so I change it to a space.
    public static String cleanText(String text) {
        return text.replace("<br />", " ");
    }
}
