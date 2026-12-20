
package org.example;

import org.apache.commons.csv.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class App {

    public static void main(String[] args) throws IOException {

        String filename = args.length > 0
                ? args[0] : "IMDB Dataset.csv";

        int limit = args.length > 1
                ? Integer.parseInt(args[1]) : 20;

        Path input = Path.of(filename);

        if (!Files.isRegularFile(input)) {
            System.err.println("File not found: " + input);
            return;
        }

        System.out.println("Loading CoreNLP model...");

        SentimentAnalyzer analyzer = new SentimentAnalyzer();

        int positive = 0;
        int negative = 0;
        int neutral = 0;
        int correct = 0;
        int total = 0;

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        try (
            Reader reader = Files.newBufferedReader(
                    input, StandardCharsets.UTF_8);

            CSVParser parser = format.parse(reader);

            Writer writer = Files.newBufferedWriter(
                    Path.of("results.csv"),
                    StandardCharsets.UTF_8);

            CSVPrinter printer = new CSVPrinter(
                    writer,
                    CSVFormat.DEFAULT.builder()
                            .setHeader("review", "actual", "predicted")
                            .build())
        ) {
            for (CSVRecord record : parser) {

                if (limit > 0 && total >= limit) {
                    break;
                }

                String review = record.get("review");
                String actual = record.get("sentiment").trim();
                String predicted = analyzer.analyze(review);

                total++;

                switch (predicted) {
                    case "positive" -> positive++;
                    case "negative" -> negative++;
                    case "neutral" -> neutral++;
                }

                if (actual.equalsIgnoreCase(predicted)) {
                    correct++;
                }

                printer.printRecord(review, actual, predicted);

                System.out.printf(
                        "Review %d: actual=%s, predicted=%s%n",
                        total, actual, predicted);
            }
        }

        System.out.println("\n--- Results ---");
        System.out.println("Total: " + total);
        System.out.println("Positive: " + positive);
        System.out.println("Negative: " + negative);
        System.out.println("Neutral: " + neutral);

        double accuracy = total == 0
                ? 0 : 100.0 * correct / total;

        System.out.printf("Accuracy: %.2f%%%n", accuracy);
        System.out.println("Saved to results.csv");
    }
}