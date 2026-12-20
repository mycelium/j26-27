package org.demakov;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.demakov.analysis.SentimentAnalyzer;
import org.demakov.io.ReviewReader;
import org.demakov.model.Review;
import org.demakov.model.Sentiment;

public class App {
    public static void main(String[] args) throws IOException {
        run(args, System.out);
    }

    static void run(String[] args, PrintStream out) throws IOException {
        Path dataset = Path.of("data", "IMDB Dataset.csv");
        Path output = null;
        int limit = Integer.MAX_VALUE;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--limit") && i + 1 < args.length) {
                try {
                    limit = Integer.parseInt(args[++i]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Лимит должен быть целым числом.", e);
                }
                if (limit < 1) {
                    throw new IllegalArgumentException("Лимит должен быть положительным.");
                }
            } else if (arg.equals("--output") && i + 1 < args.length) {
                output = Path.of(args[++i]);
            } else if (i == 0 && !arg.startsWith("-")) {
                dataset = Path.of(arg);
            } else {
                throw new IllegalArgumentException("Использование: [отзывы.csv] [--limit N] [--output отчёт.csv]");
            }
        }

        try (ReviewReader reader = new ReviewReader(dataset);
             CSVPrinter report = output == null ? null : new CSVPrinter(
                     Files.newBufferedWriter(output, StandardOpenOption.CREATE_NEW), CSVFormat.DEFAULT)) {
            if (report != null) {
                report.printRecord("id", "review", "sentiment", "predicted");
            }
            ReviewStatistics stats = new ReviewStatistics();
            if (!reader.hasNext()) {
                stats.print(out);
                return;
            }
            SentimentAnalyzer analyzer = new SentimentAnalyzer();
            while (stats.total() < limit && reader.hasNext()) {
                Review review = reader.next();
                Sentiment prediction = analyzer.analyze(review.getText());
                review.setPredictedSentiment(prediction);
                stats.add(review);
                Sentiment initial = review.getInitialSentiment();
                String expected = initial == null ? "" : initial.label();
                out.printf("%d: %s%s%n", stats.total(), prediction.label(),
                        initial == null ? "" : " (разметка: " + expected + ")");
                if (report != null) {
                    report.printRecord(stats.total(), review.getText(), expected, prediction.label());
                }
            }
            stats.print(out);
        }
    }
}
