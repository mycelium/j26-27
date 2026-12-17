package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
    public static void main(String[] args) throws IOException {
        int limit = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        Path input = Path.of(args.length > 1 ? args[1] : "IMDB Dataset.csv");
        Path output = Path.of("results.csv");

        if (limit < 0) {
            throw new IllegalArgumentException("The review limit cannot be negative");
        }
        if (Files.exists(output) && Files.isSameFile(input, output)) {
            throw new IllegalArgumentException("Choose an input file other than results.csv");
        }

        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (CSVParser reviews = format.parse(Files.newBufferedReader(input))) {
            if (!reviews.getHeaderMap().containsKey("review")) {
                throw new IllegalArgumentException("The CSV file must contain a review column");
            }

            try (CSVPrinter results = new CSVPrinter(Files.newBufferedWriter(output), CSVFormat.DEFAULT)) {
                analyzeReviews(reviews, results, limit);
            }
        }
        System.out.println("Results: " + output.toAbsolutePath());
    }

    private static void analyzeReviews(CSVParser reviews, CSVPrinter results, int limit) throws IOException {
        SentimentAnalyzer analyzer = new SentimentAnalyzer();
        int total = 0;
        int labeled = 0;
        int correct = 0;

        results.printRecord("review", "sentiment", "prediction");
        for (CSVRecord record : reviews) {
            String review = record.get("review");
            String expected = record.isSet("sentiment") ? record.get("sentiment").strip() : "";
            String prediction = analyzer.analyze(review);
            results.printRecord(review, expected, prediction);
            total++;

            if (!expected.isEmpty()) {
                labeled++;
                if (prediction.equalsIgnoreCase(expected)) {
                    correct++;
                }
            }

            System.out.printf("%d. %s%n", total, prediction);
            if (total == limit) {
                break;
            }
        }

        System.out.println("Reviews processed: " + total);
        if (labeled > 0) {
            System.out.printf("Accuracy: %.2f%% (%d/%d)%n", 100.0 * correct / labeled, correct, labeled);
        }
    }
}
