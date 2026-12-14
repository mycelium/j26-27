package starkova.sentiment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.regex.Pattern;

import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;

public final class App {
    private static final Pattern HTML_BREAK = Pattern.compile("(?i)<br\\s*/?\\s*>");
    private static final int NEUTRAL_SCORE = 2;
    private static final String USAGE = "Usage: sentiments <input.csv> [max-reviews]";
    private static final CSVFormat INPUT_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .get();

    private final StanfordCoreNLP pipeline;

    App() {
        var properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        properties.setProperty("ssplit.newlineIsSentenceBreak", "two");
        properties.setProperty("parse.buildgraphs", "false");
        // CoreNLP falls back to a flat parse for unusually long sentences.
        properties.setProperty("parse.maxlen", "100");
        pipeline = new StanfordCoreNLP(properties);
    }

    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--help")) {
            System.out.println(USAGE);
            return;
        }
        if (args.length == 0 || args.length > 2) {
            System.err.println(USAGE);
            System.exit(2);
        }

        try {
            long limit = args.length == 2 ? Long.parseLong(args[1]) : Long.MAX_VALUE;
            if (limit < 1) {
                throw new NumberFormatException();
            }
            printPredictions(Path.of(args[0]), limit);
        } catch (NumberFormatException e) {
            System.err.println("max-reviews must be a positive integer.");
            System.exit(2);
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    String classify(String review) {
        String text = HTML_BREAK.matcher(review).replaceAll("\n\n");
        if (text.isBlank()) {
            return "neutral";
        }
        var document = new CoreDocument(text);
        pipeline.annotate(document);

        long balance = 0;
        for (var sentence : document.sentences()) {
            int score = RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree());
            // Shift the 0-4 scale so neutral contributes zero.
            balance += score - NEUTRAL_SCORE;
        }
        if (balance > 0) {
            return "positive";
        }
        if (balance < 0) {
            return "negative";
        }
        return "neutral";
    }

    private static void printPredictions(Path input, long limit) throws IOException {
        try (var reader = Files.newBufferedReader(input)) {
            // Accept UTF-8 CSV with or without a byte order mark.
            reader.mark(1);
            if (reader.read() != '\ufeff') {
                reader.reset();
            }
            try (var records = INPUT_FORMAT.parse(reader)) {
                var headers = records.getHeaderNames();
                if (!headers.contains("review")) {
                    throw new IllegalArgumentException("CSV must have a review column.");
                }
                boolean hasLabels = headers.contains("sentiment");
                var app = new App();
                long count = 0;
                for (var record : records) {
                    String prediction = app.classify(record.get("review"));
                    count++;
                    if (hasLabels) {
                        String expected = record.get("sentiment");
                        System.out.printf("Review %d: %s (IMDb: %s)%n",
                                count, prediction, expected);
                    } else {
                        System.out.printf("Review %d: %s%n", count, prediction);
                    }
                    if (count == limit) {
                        break;
                    }
                }
                System.out.printf("Classified %d reviews.%n", count);
            }
        }
    }
}
