package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 3) {
            System.err.println("Укажите путь к CSV-файлу с отзывами.");
            System.err.println("Пример запуска: imdb.csv 20 result.csv");
            return;
        }

        Path input = Path.of(args[0]);
        int limit = args.length > 1 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
        Path output = Path.of(args.length > 2 ? args[2] : "result.csv");

        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())
                || (Files.exists(output) && Files.isSameFile(input, output))) {
            throw new IllegalArgumentException("Для результата укажите другой файл.");
        }

        CSVFormat inputFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        int processed = 0;

        try (var reader = Files.newBufferedReader(input);
             var parser = inputFormat.parse(reader)) {
            var headers = parser.getHeaderMap();
            if (!headers.containsKey("review")) {
                throw new IllegalArgumentException("В CSV-файле должна быть колонка review.");
            }

            boolean hasExpected = headers.containsKey("sentiment");
            SentimentAnalyzer analyzer = new SentimentAnalyzer();

            try (var writer = Files.newBufferedWriter(output);
                 var printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
                printer.printRecord("review", "predicted", "expected");

                var records = parser.iterator();
                while (processed < limit && records.hasNext()) {
                    var record = records.next();
                    String review = record.get("review");
                    String text = review.replaceAll("<br\\s*/?>", " ");
                    Sentiment predicted = analyzer.analyze(text);
                    String expected = hasExpected ? record.get("sentiment") : "";

                    printer.printRecord(review, predicted.label(), expected);
                    processed++;
                }
            }
        }

        System.out.println("Обработано отзывов: " + processed);
        System.out.println("Результат сохранён в файл: " + output.toAbsolutePath());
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