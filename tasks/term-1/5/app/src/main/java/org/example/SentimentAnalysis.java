package org.example;

import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;

public class SentimentAnalysis {
    private static final Pattern HTML_BREAK = Pattern.compile("(?i)<br\\s*/?\\s*>");
    private static final double SENTIMENT_THRESHOLD = 0.05;
    private static final CSVFormat REPORT_FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader("id", "review", "original_sentiment", "predicted_sentiment").build();

    private final StanfordCoreNLP pipeline;

    public SentimentAnalysis() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        properties.setProperty("parse.buildgraphs", "false");
        // Для предложений длиннее 100 токенов используем упрощённый разбор.
        properties.setProperty("parse.maxlen", "100");
        pipeline = new StanfordCoreNLP(properties);
    }

    public String analyzeReview(String review) {
        String text = HTML_BREAK.matcher(review).replaceAll(" ").strip();
        if (text.isEmpty()) {
            return "neutral";
        }

        CoreDocument document = pipeline.processToCoreDocument(text);
        int score = 0;
        for (CoreSentence sentence : document.sentences()) {
            // У CoreNLP пять оценок от 0 до 4, нейтральной соответствует 2.
            score += RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree()) - 2;
        }

        int sentenceCount = document.sentences().size();
        double average = sentenceCount == 0 ? 0 : (double) score / sentenceCount;
        if (average >= SENTIMENT_THRESHOLD) {
            return "positive";
        }
        if (average <= -SENTIMENT_THRESHOLD) {
            return "negative";
        }
        return "neutral";
    }

    private static void analyzeFile(Path path, int limit, CSVPrinter report) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }
            try (CSVParser records = format.parse(reader)) {
                analyzeRecords(records, limit, report);
            }
        }
    }

    private static void analyzeRecords(CSVParser records, int limit, CSVPrinter report) throws IOException {
        if (!records.getHeaderMap().containsKey("review")) {
            throw new IOException("Missing column: review");
        }

        System.out.println("review_id,sentiment");
        Iterator<CSVRecord> iterator = records.iterator();
        if (!iterator.hasNext()) {
            return;
        }

        SentimentAnalysis analyzer = new SentimentAnalysis();
        int positive = 0;
        int negative = 0;
        int neutral = 0;
        int labeled = 0;
        int correct = 0;
        for (int processed = 0; processed < limit && iterator.hasNext(); processed++) {
            CSVRecord record = iterator.next();
            if (!record.isConsistent()) {
                throw new IOException("Wrong number of fields in record " + record.getRecordNumber());
            }
            long id = record.getRecordNumber();
            String review = record.get("review");
            String original = record.isMapped("sentiment") ? record.get("sentiment") : "";
            String prediction = analyzer.analyzeReview(review);
            System.out.println(id + "," + prediction);
            if (report != null) {
                report.printRecord(id, review, original, prediction);
            }

            switch (prediction) {
                case "positive" -> positive++;
                case "negative" -> negative++;
                case "neutral" -> neutral++;
            }
            String expected = original.strip().toLowerCase(Locale.ROOT);
            if (expected.equals("positive") || expected.equals("negative") || expected.equals("neutral")) {
                labeled++;
                if (expected.equals(prediction)) {
                    correct++;
                }
            }
        }
        System.err.printf("Processed %d reviews (positive: %d, negative: %d, neutral: %d)%n",
                positive + negative + neutral, positive, negative, neutral);
        if (labeled > 0) {
            System.err.printf(Locale.ROOT, "Accuracy: %.2f%% (%d of %d labeled reviews)%n",
                    100.0 * correct / labeled, correct, labeled);
        }
    }

    private static void analyzeWithReport(Path source) throws IOException {
        Path input = source.toAbsolutePath().normalize();
        if (!Files.isRegularFile(input)) {
            throw new NoSuchFileException(input.toString());
        }
        String name = input.getFileName().toString();
        String stem = name.toLowerCase(Locale.ROOT).endsWith(".csv")
                ? name.substring(0, name.length() - 4) : name;
        Path output = input.resolveSibling(stem + "-sentiments.csv");
        Path temporary = Files.createTempFile(output.getParent(), ".sentiments-", ".tmp");
        try {
            try (CSVPrinter report = REPORT_FORMAT.print(Files.newBufferedWriter(temporary))) {
                analyzeFile(input, Integer.MAX_VALUE, report);
            }
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
            System.err.println("Report saved to: " + output);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static void main(String[] args) {
        if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
            printUsage();
            return;
        }

        try {
            if (args.length == 0 || args.length > 2 || args[0].isBlank()) {
                throw new IllegalArgumentException("Expected a CSV filename and an optional positive limit.");
            }
            Path path = Path.of(args[0]);
            int limit = args.length == 2 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
            if (limit <= 0) {
                throw new IllegalArgumentException("The review limit must be positive.");
            }
            if (args.length == 1) {
                analyzeWithReport(path);
            } else {
                analyzeFile(path, limit, null);
            }
        } catch (NoSuchFileException e) {
            System.err.println("File not found: " + e.getFile());
            System.exit(1);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            printUsage();
            System.exit(2);
        } catch (IOException | UncheckedIOException e) {
            System.err.println("Reading error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void printUsage() {
        System.err.println("Usage: sentiments <file.csv> [positive limit]");
    }
}
