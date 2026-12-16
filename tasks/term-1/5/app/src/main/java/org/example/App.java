package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import org.apache.commons.csv.CSVException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

public class App {
    private static final CSVFormat INPUT_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW)
            .get();
    private static final CSVFormat REPORT_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader("review_number", "review", "sentiment", "prediction")
            .get();
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern HTML_BREAK = Pattern.compile("<br(?=[\\s/>])[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");

    record Result(Path report, long total, long matches) {}

    public static void main(String[] args) {
        if (args.length != 1 || args[0].isBlank()) {
            System.err.println("Укажите один аргумент: путь к CSV-файлу с отзывами в UTF-8.");
            System.exit(1);
            return;
        }

        try {
            Result result = analyze(Path.of(args[0]), App::createScorer);
            System.out.println("Отчёт: " + result.report());
            System.out.println("Обработано отзывов: " + result.total());
            if (result.total() == 0) {
                System.out.println("Доля совпадений: не определена (0 отзывов).");
            } else {
                double percentage = 100.0 * result.matches() / result.total();
                System.out.printf("Доля совпадений: %d/%d (%.2f%%)%n", result.matches(), result.total(), percentage);
            }
        } catch (IOException | InvalidPathException e) {
            System.err.printf("Ошибка обработки «%s»: %s%n", args[0], e.getMessage());
            System.exit(1);
        }
    }

    static Result analyze(Path input, Supplier<ToLongFunction<String>> createScorer) throws IOException {
        Path csv = input.toAbsolutePath();
        if (!Files.isRegularFile(csv)) {
            throw new IOException("CSV-файл недоступен или путь не указывает на обычный файл.");
        }

        try (BufferedReader reader = Files.newBufferedReader(csv, UTF_8);
             CSVParser parser = openCsv(reader)) {
            if (!parser.getHeaderNames().containsAll(List.of("review", "sentiment"))) {
                throw new IOException("В заголовке CSV нужны столбцы review и sentiment.");
            }

            Path report = csv.resolveSibling(csv.getFileName() + ".report.csv");
            Path temporaryReport = Files.createTempFile(csv.getParent(), ".sentiment-", ".tmp");
            try {
                Result result;
                try (BufferedWriter writer = Files.newBufferedWriter(temporaryReport, UTF_8);
                     CSVPrinter printer = REPORT_FORMAT.print(writer)) {
                    result = writeReport(parser, printer, report, createScorer.get());
                }
                Files.move(temporaryReport, report, REPLACE_EXISTING);
                return result;
            } finally {
                Files.deleteIfExists(temporaryReport);
            }
        }
    }

    private static CSVParser openCsv(BufferedReader reader) throws IOException {
        try {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }
            return CSVParser.builder().setReader(reader).setFormat(INPUT_FORMAT).get();
        } catch (CharacterCodingException e) {
            throw new IOException("Файл содержит некорректный текст UTF-8.", e);
        } catch (CSVException | IllegalArgumentException e) {
            throw new IOException("Повреждён заголовок CSV: " + e.getMessage(), e);
        }
    }

    private static Result writeReport(
            CSVParser parser, CSVPrinter printer, Path report, ToLongFunction<String> scoreReview
    ) throws IOException {
        long total = 0;
        long matches = 0;
        try {
            for (CSVRecord record : parser) {
                long number = total + 1;
                if (!record.isConsistent()) {
                    throw new IOException("Отзыв №%d: ожидалось %d полей CSV, получено %d."
                            .formatted(number, parser.getHeaderNames().size(), record.size()));
                }

                String review = record.get("review");
                String sentiment = record.get("sentiment");
                String text = prepareText(review);
                long score = text.isEmpty() ? 0 : scoreReview.applyAsLong(text);
                String prediction = switch (Long.signum(score)) {
                    case 1 -> "positive";
                    case -1 -> "negative";
                    default -> "neutral";
                };
                printer.printRecord(number, review, sentiment, prediction);
                total++;
                if (sentiment.equals(prediction)) {
                    matches++;
                }
            }
        } catch (UncheckedIOException e) {
            throw new IOException("Не удалось прочитать отзыв №%d из CSV: %s"
                    .formatted(total + 1, e.getCause().getMessage()), e.getCause());
        }
        return new Result(report, total, matches);
    }

    private static String prepareText(String review) {
        String text = WHITESPACE.matcher(review).replaceAll(" ");
        text = HTML_BREAK.matcher(text).replaceAll("\n");
        return HTML_TAG.matcher(text).replaceAll(" ").strip();
    }

    private static ToLongFunction<String> createScorer() {
        System.out.println("Загрузка модели Stanford CoreNLP...");
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,pos,lemma,parse,sentiment");
        properties.setProperty("ssplit.newlineIsSentenceBreak", "always");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(properties);

        return text -> {
            long score = 0;
            for (CoreMap sentence : pipeline.process(text).get(CoreAnnotations.SentencesAnnotation.class)) {
                var tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
                score += RNNCoreAnnotations.getPredictedClass(tree) - 2;
            }
            return score;
        };
    }
}
