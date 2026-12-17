
package org.example;

import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.Reader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.List;
import java.util.ArrayList;

public class App {

    private static StanfordCoreNLP createPipeline() {
        Properties properties = new Properties();

        properties.setProperty(
                "annotators",
                "tokenize,ssplit,parse,sentiment"
        );

        return new StanfordCoreNLP(properties);
    }

    private static String cleanText(String text) {
        return text
                .replaceAll("(?i)<br\\s*/?>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\\s+", " ")
                .trim();
    }

    static String analyzeSentiment(
            StanfordCoreNLP pipeline,
            String review
    ) {

        if (review == null || review.trim().isEmpty()) {
            return "neutral";
        }

        Annotation annotation = new Annotation(cleanText(review));

        pipeline.annotate(annotation);

        List<CoreMap> sentences =
                annotation.get(CoreAnnotations.SentencesAnnotation.class);

        if (sentences == null || sentences.isEmpty()) {
            return "neutral";
        }

        double totalScore = 0;
        int sentenceCount = 0;

        for (CoreMap sentence : sentences) {

            String sentiment = sentence.get(
                    SentimentCoreAnnotations.SentimentClass.class
            );

            if (sentiment == null) {
                continue;
            }

            switch (sentiment.toLowerCase()) {
                case "very negative":
                    totalScore += 0;
                    break;

                case "negative":
                    totalScore += 1;
                    break;

                case "neutral":
                    totalScore += 2;
                    break;

                case "positive":
                    totalScore += 3;
                    break;

                case "very positive":
                    totalScore += 4;
                    break;

                default:
                    continue;
            }

            sentenceCount++;
        }

        if (sentenceCount == 0) {
            return "neutral";
        }

        double averageScore = totalScore / sentenceCount;

        return classify(averageScore);
    }

    static String classify(double averageScore) {
        if (averageScore <= 1.5) {
            return "negative";
        } else if (averageScore >= 2.5) {
            return "positive";
        } else {
            return "neutral";
        }
    }

    public static void main(String[] args) throws Exception {

        if (args.length < 1 || args.length > 2) {
            System.out.println(
                    "Использование: ./gradlew :app:run --args=\"путь_к_CSV [количество]\""
            );
            return;
        }

        Path inputFile = Path.of(args[0]);

        int limit = args.length == 2
                ? Integer.parseInt(args[1])
                : Integer.MAX_VALUE;

        if (limit < 1) {
            throw new IllegalArgumentException(
                    "Количество отзывов должно быть положительным числом."
            );
        }

        Path outputFile = Path.of("IMDB_with_sentiment.csv");

        System.out.println("Загрузка датасета: " + inputFile);

        System.out.println("Инициализация Stanford CoreNLP...");

        StanfordCoreNLP pipeline = createPipeline();

        System.out.println("Анализатор успешно запущен!");

        int positiveCount = 0;
        int negativeCount = 0;
        int neutralCount = 0;
        int processedCount = 0;

        CSVFormat inputFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        CSVFormat outputFormat = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "review",
                        "sentiment",
                        "predicted_sentiment"
                )
                .build();

        try (
                Reader reader = Files.newBufferedReader(
                        inputFile,
                        StandardCharsets.UTF_8
                );

                CSVParser parser = inputFormat.parse(reader);

                BufferedWriter writer = Files.newBufferedWriter(
                        outputFile,
                        StandardCharsets.UTF_8
                );

                CSVPrinter printer = new CSVPrinter(
                        writer,
                        outputFormat
                )
        ) {

            if (!parser.getHeaderMap().containsKey("review")
                    || !parser.getHeaderMap().containsKey("sentiment")) {
                throw new IllegalArgumentException(
                        "В CSV должны присутствовать столбцы review и sentiment"
                );
            }

            for (CSVRecord record : parser) {

                String review = record.get("review");
                String originalSentiment = record.get("sentiment");

                String predictedSentiment =
                        analyzeSentiment(pipeline, review);

                switch (predictedSentiment) {
                    case "positive":
                        positiveCount++;
                        break;

                    case "negative":
                        negativeCount++;
                        break;

                    case "neutral":
                        neutralCount++;
                        break;
                }

                printer.printRecord(
                        review,
                        originalSentiment,
                        predictedSentiment
                );

                processedCount++;

                if (processedCount % 100 == 0) {
                    System.out.println(
                            "Обработано отзывов: " + processedCount
                    );
                }
            }
        }

        System.out.println("\n========== РЕЗУЛЬТАТЫ ==========");

        System.out.println("Всего обработано: " + processedCount);
        System.out.println("Positive: " + positiveCount);
        System.out.println("Negative: " + negativeCount);
        System.out.println("Neutral: " + neutralCount);

        System.out.println("\nРезультаты сохранены в файл: "
                + outputFile.toAbsolutePath());

        System.out.println("================================");
    }

    public String getGreeting() {
        return "Sentiment Analysis with CoreNLP";
    }
}
