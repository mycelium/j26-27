
package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.trees.Tree;
import edu.stanford.nlp.util.CoreMap;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class App {

    private final StanfordCoreNLP pipeline;

    public App() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");

        pipeline = new StanfordCoreNLP(properties);
    }

    public double analyzeReview(String review) {
        if (review == null || review.isBlank()) {
            return 2.0;
        }

        String text = review
                .replaceAll("(?i)<br\\s*/?>", " ")
                .replaceAll("<[^>]*>", " ")
                .trim();

        Annotation document = new Annotation(text);
        pipeline.annotate(document);

        var sentences = document.get(CoreAnnotations.SentencesAnnotation.class);

        if (sentences == null || sentences.isEmpty()) {
            return 2.0;
        }

        int totalScore = 0;
        int sentenceCount = 0;

        for (CoreMap sentence : sentences) {
            Tree tree = sentence.get(
                    SentimentCoreAnnotations.SentimentAnnotatedTree.class
            );

            if (tree != null) {
                totalScore += RNNCoreAnnotations.getPredictedClass(tree);
                sentenceCount++;
            }
        }

        if (sentenceCount == 0) {
            return 2.0;
        }

        return (double) totalScore / sentenceCount;
    }

    public static String getSentiment(double score) {
        if (score < 1.5) {
            return "negative";
        }

        if (score > 2.5) {
            return "positive";
        }

        return "neutral";
    }

    public void processDataset(String fileName, int limit) throws IOException {
        Path path = Path.of(fileName);

        if (!Files.isRegularFile(path)) {
            throw new IOException(
                    "Dataset file not found: " + path.toAbsolutePath()
            );
        }

        int total = 0;
        int correct = 0;
        int positive = 0;
        int negative = 0;
        int neutral = 0;

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (FileReader reader = new FileReader(
                path.toFile(), StandardCharsets.UTF_8
        );
             CSVParser parser = format.parse(reader)) {

            if (!parser.getHeaderMap().containsKey("review")
                    || !parser.getHeaderMap().containsKey("sentiment")) {
                throw new IOException(
                        "CSV must contain 'review' and 'sentiment' columns."
                );
            }

            for (CSVRecord record : parser) {
                if (total >= limit) {
                    break;
                }

                String review = record.get("review");
                String expected = record.get("sentiment")
                        .trim()
                        .toLowerCase();

                double score = analyzeReview(review);
                String predicted = getSentiment(score);

                switch (predicted) {
                    case "positive" -> positive++;
                    case "negative" -> negative++;
                    case "neutral" -> neutral++;
                    default -> throw new IllegalStateException(
                            "Unknown sentiment: " + predicted
                    );
                }

                if (predicted.equals(expected)) {
                    correct++;
                }

                total++;

                if (total <= 5) {
                    System.out.println("Review #" + total);
                    System.out.println("Expected: " + expected);
                    System.out.println("Predicted: " + predicted);
                    System.out.println("Average score: " + score);
                    System.out.println("--------------------------------");
                }

                if (total % 100 == 0) {
                    System.out.println("Processed reviews: " + total);
                }
            }
        }

        if (total == 0) {
            System.out.println("Dataset is empty.");
            return;
        }

        System.out.println("\n========== RESULTS ==========");
        System.out.println("Total reviews: " + total);
        System.out.println("Correct predictions: " + correct);
        System.out.printf(
                "Accuracy: %.2f%%%n",
                correct * 100.0 / total
        );

        System.out.println("\nPredicted classes:");
        System.out.println("Positive: " + positive);
        System.out.println("Negative: " + negative);
        System.out.println("Neutral: " + neutral);
    }

    public static void main(String[] args) {
        String fileName = args.length > 0
                ? args[0]
                : "IMDB Dataset.csv";

        int limit = Integer.MAX_VALUE;

        if (args.length > 1) {
            try {
                limit = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid review limit: " + args[1]);
                return;
            }
        }

        if (limit <= 0) {
            System.out.println("The review limit must be greater than zero.");
            return;
        }

        try {
            App app = new App();
            app.processDataset(fileName, limit);
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
