package boris.task5;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.Locale;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

public class App {

    public static void main(String[] args) throws IOException {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize, ssplit, parse, sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        String csvFileName = "IMDB Dataset.csv";
        InputStream inputStream = App.class.getClassLoader().getResourceAsStream(csvFileName);
        if (inputStream == null) {
            System.err.println("Ошибка: Файл не найден в resources: " + csvFileName);
            return;
        }
        int limit = 10;
        if (args.length > 0) {
            try {
                limit = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Ошибка: аргумент должен быть целым числом. Используем значение по умолчанию: 10.");
            }
        } else {
            System.out.println("Аргумент не передан. По умолчанию обрабатываем первые " + limit + " отзывов.");
        }
        int processed = 0;
        int correct = 0;
        int predictedPositive = 0;
        int predictedNegative = 0;
        int predictedNeutral = 0;
        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .build();
        try (Reader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            CSVParser parser = csvFormat.parse(reader)) {
            System.out.println("№\t|actual\t\t|predicted\t|review");
            for (CSVRecord record : parser) {
                if (limit > 0 && processed >= limit) {
                    break;
                }
                if (!record.isMapped("review") || !record.isMapped("sentiment")) {
                    throw new IllegalArgumentException(
                            "CSV должен содержать колонки 'review' и 'sentiment'"
                    );
                }
                String reviewText = record.get("review");
                String expected = record.get("sentiment").trim().toLowerCase(Locale.ROOT);
                if (reviewText == null || reviewText.isBlank()) {
                    continue;
                }
                reviewText = cleanText(reviewText);
                String predicted = analyzeReview(pipeline, reviewText);
                processed++;
                if (expected.equals(predicted)) {
                    correct++;
                }
                switch (predicted) {
                    case "positive" -> predictedPositive++;
                    case "negative" -> predictedNegative++;
                    default -> predictedNeutral++;
                }
                String preview = reviewText.substring(0, Math.min(80, reviewText.length()));
                System.out.printf("%d\t|%s\t|%s\t|%s...%n", processed, expected, predicted, preview);
            }
        }
        System.out.printf("\nОбработано отзывов: %d%n", processed);
        System.out.printf("positive: %d%n", predictedPositive);
        System.out.printf("negative: %d%n", predictedNegative);
        System.out.printf("neutral:  %d%n", predictedNeutral);
        if (processed > 0) {
            double accuracy = (double) correct / processed * 100;
            System.out.printf("Accuracy: %.2f%%%n", accuracy);
        }
    }

    private static String cleanText(String text) {
        if (text == null) {
            return "";
        }
        return text
            .replaceAll("(?i)<br\\s*/?>", " ")
            .replaceAll("([.!?])([A-Za-z])", "$1 $2")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private static String analyzeReview(StanfordCoreNLP pipeline, String text) {
        Annotation annotation = new Annotation(text);
        pipeline.annotate(annotation);
        List<CoreMap> sentences = annotation.get(CoreAnnotations.SentencesAnnotation.class);
        if (sentences == null || sentences.isEmpty()) {
            return "neutral";
        }
        int score = 0;
        int validSentences = 0;
        for (CoreMap sentence : sentences) {
            String sentiment = sentence.get(SentimentCoreAnnotations.SentimentClass.class);
            if (sentiment == null) {
                continue;
            }
            validSentences++;
            switch (sentiment.toLowerCase(Locale.ROOT)) {
                case "very positive" -> score += 2;
                case "positive" -> score += 1;
                case "negative" -> score -= 1;
                case "very negative" -> score -= 2;
                default -> {}
            }
        }
        if (validSentences == 0) {
            return "neutral";
        }
        double averageScore = (double) score / validSentences;
        if (averageScore > 0.05) {
            return "positive";
        }
        if (averageScore < -0.05) {
            return "negative";
        }
        return "neutral";
    }
}