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
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static java.nio.charset.StandardCharsets.UTF_8;

public class App {
    private static final double NEGATIVE_LIMIT = 1.3;
    private static final double POSITIVE_LIMIT = 2.7;

    public static String removeHtml(String review) {
        return review.replaceAll("(?i)<br\\s*/?>", " ").trim();
    }

    public static String labelFromScore(double avgScore) {
        if (avgScore < NEGATIVE_LIMIT) {
            return "negative";
        }
        if (avgScore > POSITIVE_LIMIT) {
            return "positive";
        }
        return "neutral";
    }

    public static String classifyReview(StanfordCoreNLP pipeline, String text) {
        if (text.isEmpty()) {
            return "neutral";
        }

        Annotation annotation = new Annotation(text);
        pipeline.annotate(annotation);

        List<CoreMap> sentences = annotation.get(CoreAnnotations.SentencesAnnotation.class);

        double scoreSum = 0;
        int wordCount = 0;

        for (CoreMap sentence : sentences) {
            Tree tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
            int score = RNNCoreAnnotations.getPredictedClass(tree);
            int words = sentence.get(CoreAnnotations.TokensAnnotation.class).size();

            scoreSum += score * words;
            wordCount += words;
        }

        if (wordCount == 0) {
            return "neutral";
        }
        return labelFromScore(scoreSum / wordCount);
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 2) {
            throw new IllegalArgumentException("Usage: input.csv [limit]");
        }

        String inputFile = args[0];
        int limit = args.length == 2 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
        if (limit <= 0) {
            throw new IllegalArgumentException("Review limit must be positive");
        }

        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(properties);

        int count = 0;
        int neutralTotal = 0;
        int checked = 0; 
        int matches = 0;

        CSVFormat readFormat = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();

        try (BufferedReader reader = Files.newBufferedReader(Path.of(inputFile), UTF_8);
             CSVParser parser = readFormat.parse(reader);
             BufferedWriter writer = Files.newBufferedWriter(Path.of("data/results.csv"), UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {

            printer.printRecord("review", "predicted", "dataset");

            for (CSVRecord record : parser) {
                if (count >= limit) {
                    break;
                }

                String review = record.get("review");
                String dataset = record.get("sentiment").trim();
                String predicted = classifyReview(pipeline, removeHtml(review));

                printer.printRecord(review, predicted, dataset);
                count++;

                if (predicted.equals("neutral")) {
                    neutralTotal++;
                } else {
                    checked++;
                    if (predicted.equals(dataset)) {
                        matches++;
                    }
                }

                System.out.println("#" + count + " -> " + predicted + " (expected: " + dataset + ")");
            }
        }

        System.out.println("Total reviews: " + count);
        System.out.println("Neutral predictions: " + neutralTotal);
        System.out.println("Correct (excluding neutral): " + matches + " of " + checked);
        if (checked > 0) {
            System.out.printf("Accuracy (excluding neutral): %.2f%%%n", 100.0 * matches / checked);
        }
        System.out.println("Saved to data/results.csv");
    }
}