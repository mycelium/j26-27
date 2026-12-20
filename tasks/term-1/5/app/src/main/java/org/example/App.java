package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class App {
    public static void main(String[] args) {
        if (args.length > 2) {
            System.err.println("Использование: App [файл.csv] [количество отзывов]");
            System.exit(1);
        }

        try {
            Path input = Path.of(args.length == 0 ? "example.csv" : args[0]);
            int limit = args.length == 2 ? parseLimit(args[1]) : 0;
            Path output = input.resolveSibling(input.getFileName() + ".predictions.csv");

            long count = analyzeReviews(input, output, limit);
            System.out.println("Обработано отзывов: " + count);
            System.out.println("Результаты: " + output);
        } catch (NumberFormatException exception) {
            System.err.println("Количество отзывов должно быть целым числом");
            System.exit(1);
        } catch (IOException | UncheckedIOException | IllegalArgumentException exception) {
            System.err.println("Ошибка обработки отзывов: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static int parseLimit(String value) {
        int limit = Integer.parseInt(value);
        if (limit < 1) {
            throw new IllegalArgumentException("Количество отзывов должно быть положительным");
        }
        return limit;
    }

    static long analyzeReviews(Path input, Path output, int limit) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setMaxRows(limit).get();

        try (var reader = Files.newBufferedReader(input);
             var reviews = format.parse(reader)) {
            if (!reviews.getHeaderNames().contains("review")) {
                throw new IllegalArgumentException("В CSV отсутствует столбец review");
            }

            SentimentAnalyzer analyzer = new SentimentAnalyzer();
            long count = 0;
            try (var writer = Files.newBufferedWriter(output);
                 CSVPrinter report = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
                report.printRecord("review", "sentiment", "prediction");
                for (CSVRecord record : reviews) {
                    if (!record.isConsistent()) {
                        throw new IllegalArgumentException("Неверное число полей в записи " + record.getRecordNumber());
                    }

                    String review = record.get("review");
                    String sentiment = record.isMapped("sentiment") ? record.get("sentiment") : "";
                    String prediction = analyzer.analyze(review);
                    report.printRecord(review, sentiment, prediction);
                    count++;
                    System.out.println("Отзыв " + count + ": " + prediction);
                }
            }
            return count;
        }
    }
}
