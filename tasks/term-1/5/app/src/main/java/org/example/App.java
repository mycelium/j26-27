package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class App {
    private static final Path DEFAULT_INPUT = Path.of("IMDB Dataset.csv");
    private static final Path DEFAULT_OUTPUT = Path.of("artifacts", "sentiment_predictions.csv");

    private App() { }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--help")) {
            printUsage();
            return;
        }

        Path input = DEFAULT_INPUT;
        Path output = DEFAULT_OUTPUT;
        int limit = Integer.MAX_VALUE;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--input" -> input = Path.of(requireValue(args, ++i, "--input"));
                case "--output" -> output = Path.of(requireValue(args, ++i, "--output"));
                case "--limit" -> limit = Integer.parseInt(requireValue(args, ++i, "--limit"));
                default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
            }
        }

        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("Input file does not exist: " + input);
        }
        validateDistinctPaths(input, output);

        Path outputDirectory = output.toAbsolutePath().getParent();
        if (outputDirectory != null) {
            Files.createDirectories(outputDirectory);
        }

        EvaluationResult result = processFile(input, output, limit, new SentimentAnalyzer());
        System.out.println("Processed reviews: " + result.processed());
        System.out.println("Correct predictions: " + result.correct());
        System.out.printf(Locale.ROOT, "Accuracy: %.2f%%%n", result.accuracy() * 100);
        System.out.println("Results: " + output);
    }

    static EvaluationResult processFile(
            Path input,
            Path output,
            int limit,
            SentimentAnalyzer analyzer
    ) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        Path absoluteOutput = output.toAbsolutePath();
        Path temporaryOutput = Files.createTempFile(absoluteOutput.getParent(), ".sentiment-", ".tmp");
        try {
            EvaluationResult result;
            try (CSVParser parser = CSVParser.parse(input, StandardCharsets.UTF_8, format)) {
                if (!parser.getHeaderMap().containsKey("review")
                        || !parser.getHeaderMap().containsKey("sentiment")) {
                    throw new IOException("CSV must contain review and sentiment columns.");
                }

                int processed = 0;
                int correct = 0;
                try (BufferedWriter writer = Files.newBufferedWriter(temporaryOutput, StandardCharsets.UTF_8);
                     CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
                    printer.printRecord("review", "sentiment", "prediction", "correct");
                    for (CSVRecord record : parser) {
                        if (processed == limit) {
                            break;
                        }

                        String review = record.get("review");
                        SentimentAnalyzer.Sentiment actual = parseSentiment(record.get("sentiment"));
                        SentimentAnalyzer.Sentiment prediction = analyzer.classify(review);
                        boolean isCorrect = actual == prediction;

                        printer.printRecord(
                                review,
                                actual.name().toLowerCase(Locale.ROOT),
                                prediction.name().toLowerCase(Locale.ROOT),
                                isCorrect
                        );
                        processed++;
                        if (isCorrect) {
                            correct++;
                        }
                    }
                }
                result = new EvaluationResult(processed, correct);
            }

            try {
                Files.move(
                        temporaryOutput,
                        absoluteOutput,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryOutput, absoluteOutput, StandardCopyOption.REPLACE_EXISTING);
            }
            return result;
        } finally {
            Files.deleteIfExists(temporaryOutput);
        }
    }

    static void validateDistinctPaths(Path input, Path output) throws IOException {
        Path absoluteInput = input.toAbsolutePath().normalize();
        Path absoluteOutput = output.toAbsolutePath().normalize();
        if (absoluteInput.equals(absoluteOutput)
                || (Files.exists(absoluteOutput) && Files.isSameFile(absoluteInput, absoluteOutput))) {
            throw new IllegalArgumentException("Input and output paths must be different.");
        }
    }

    private static SentimentAnalyzer.Sentiment parseSentiment(String value) throws IOException {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "positive" -> SentimentAnalyzer.Sentiment.POSITIVE;
            case "negative" -> SentimentAnalyzer.Sentiment.NEGATIVE;
            case "neutral" -> SentimentAnalyzer.Sentiment.NEUTRAL;
            default -> throw new IOException("Unknown sentiment label: " + value);
        };
    }

    private static String requireValue(String[] args, int index, String option) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Missing value for " + option);
        }
        return args[index];
    }

    private static void printUsage() {
        System.out.println("Usage: app [--input <csv>] [--output <csv>] [--limit <count>]");
        System.out.println("CSV columns: review,sentiment");
    }

    record EvaluationResult(int processed, int correct) {
        double accuracy() {
            return processed == 0 ? 0.0 : (double) correct / processed;
        }
    }
}
