package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 3) {
            System.err.println("Usage: <dataset.csv> [limit] [output.csv]");
            return;
        }

        Path input = Path.of(args[0]);
        int limit = args.length > 1 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
        Path output = Path.of(args.length > 2 ? args[2] : "result.csv");

        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())
                || (Files.exists(output) && Files.isSameFile(input, output))) {
            throw new IllegalArgumentException("Input and output must be different files.");
        }

        CSVFormat inputFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        int processed = 0;
        try (CSVParser reader = inputFormat.parse(Files.newBufferedReader(input))) {
            if (!reader.getHeaderMap().containsKey("review")) {
                throw new IllegalArgumentException("The input CSV must have a review column.");
            }

            boolean hasExpected = reader.getHeaderMap().containsKey("sentiment");
            SentimentAnalyzer analyzer = new SentimentAnalyzer();

            try (CSVPrinter writer = new CSVPrinter(
                    Files.newBufferedWriter(output), CSVFormat.DEFAULT)) {
                writer.printRecord("review", "predicted", "expected");

                var records = reader.iterator();
                while (processed < limit && records.hasNext()) {
                    CSVRecord record = records.next();
                    String review = record.get("review");
                    String text = review.replaceAll("<br\\s*/?>", " ");
                    Sentiment predicted = analyzer.analyze(text);
                    String expected = hasExpected ? record.get("sentiment") : "";

                    writer.printRecord(review, predicted.label(), expected);
                    processed++;
                }
            }
        }

        System.out.printf("Processed %d reviews. Output: %s%n",
                processed, output.toAbsolutePath());
    }
}

class SentimentAnalyzer {
    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        pipeline = new StanfordCoreNLP(properties);
    }

    public Sentiment analyze(String review) {
        if (review == null || review.isBlank()) {
            return Sentiment.NEUTRAL;
        }

        List<CoreMap> sentences = pipeline.process(review)
                .get(CoreAnnotations.SentencesAnnotation.class);
        if (sentences.isEmpty()) {
            return Sentiment.NEUTRAL;
        }

        int sum = 0;
        for (CoreMap sentence : sentences) {
            var tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
            sum += RNNCoreAnnotations.getPredictedClass(tree);
        }

        double average = (double) sum / sentences.size();
        if (average < 1.9) {
            return Sentiment.NEGATIVE;
        }
        if (average > 2.1) {
            return Sentiment.POSITIVE;
        }
        return Sentiment.NEUTRAL;
    }
}

enum Sentiment {
    POSITIVE, NEGATIVE, NEUTRAL;

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}