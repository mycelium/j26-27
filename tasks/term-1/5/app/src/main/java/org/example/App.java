package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

public class App {

    private final StanfordCoreNLP pipeline;

    public App() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,pos,lemma,parse,sentiment");
        pipeline = new StanfordCoreNLP(properties);
    }

    public String analyze(String review) {
        review = review.replaceAll("(?i)<br\\s*/?>", " ");

        if (review.isBlank()) {
            return "neutral";
        }

        CoreDocument document = new CoreDocument(review);
        pipeline.annotate(document);

        int sum = 0;
        int count = 0;

        for (CoreSentence sentence : document.sentences()) {
            switch (sentence.sentiment().toLowerCase(Locale.ROOT)) {
                case "very positive": sum += 2; break;
                case "positive": sum += 1; break;
                case "negative": sum -= 1; break;
                case "very negative": sum -= 2; break;
                default: break;
            }
            count++;
        }

        if (count == 0) {
            return "neutral";
        }

        double average = (double) sum / count;
        return toLabel(average);
    }

    static String toLabel(double average) {
        if (average >= 0.5) {
            return "positive";
        }
        if (average <= -0.5) {
            return "negative";
        }
        return "neutral";
    }

    public void analyzeDataset(String fileName, String outputFile, int limit) throws IOException {
        CSVFormat inputFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        CSVFormat outputFormat = CSVFormat.DEFAULT.builder()
                .setHeader("review", "predicted", "original")
                .get();

        try (FileReader reader = new FileReader(fileName, StandardCharsets.UTF_8);
             CSVParser records = inputFormat.parse(reader);
             FileWriter writer = new FileWriter(outputFile, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, outputFormat)) {

            int count = 0;

            for (CSVRecord record : records) {
                if (limit >= 0 && count >= limit) {
                    break;
                }

                String review = record.get("review");
                String result = analyze(review);
                String original = record.get("sentiment");

                printer.printRecord(review, result, original);

                count++;
                System.out.println("Review " + count + ": " + result
                        + " (original: " + original + ")");
            }

            System.out.println("Processed reviews: " + count);
            System.out.println("Results saved to " + outputFile);
        }
    }

    public static void main(String[] args) {
        String fileName = "IMDB Dataset.csv";
        String outputFile = "results.csv";
        int reviewLimit = 10; // -1 means all reviews

        String[] examples = {
                "I love this movie. The acting was wonderful.",
                "This movie was terrible. I hated it.",
                "The movie is two hours long."
        };

        // Create the pipeline once and reuse it for all reviews.
        App app = new App();

        System.out.println("Examples:");
        for (String review : examples) {
            System.out.println(review + " -> " + app.analyze(review));
        }

        System.out.println("\nIMDB dataset:");
        try {
            app.analyzeDataset(fileName, outputFile, reviewLimit);
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
        }
    }
}
