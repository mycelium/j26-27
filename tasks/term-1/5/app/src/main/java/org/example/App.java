package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws IOException {
        String fileName = "reviews.csv";
        if (args.length > 0) {
            fileName = args[0];
        }

        String column = "review";
        if (args.length > 1) {
            column = args[1];
        }

        Path input = Path.of(fileName);
        Path output = Path.of("results.csv");

        if (!Files.isRegularFile(input)) {
            System.out.println("Файл не найден: " + fileName);
            return;
        }
        if (Files.exists(output) && Files.isSameFile(input, output)) {
            System.out.println("Входной файл не должен быть results.csv");
            return;
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .get();

        try (CSVParser parser = format.parse(Files.newBufferedReader(input))) {
            if (!parser.getHeaderMap().containsKey(column)) {
                System.out.println("Столбец не найден: " + column);
                System.out.println("Столбцы файла: " + parser.getHeaderNames());
                return;
            }

            Properties props = new Properties();
            props.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
            StanfordCoreNLP pipeline = new StanfordCoreNLP(props);

            try (CSVPrinter writer = new CSVPrinter(Files.newBufferedWriter(output),
                    CSVFormat.DEFAULT)) {
                writer.printRecord("review", "sentiment");
                int number = 1;

                for (CSVRecord record : parser) {
                    String review = record.get(column);
                    String result = analyzeReview(review, pipeline);

                    System.out.println(number + ". " + result);
                    writer.printRecord(review, result);
                    number++;
                }
            }
        }
        System.out.println("Результаты записаны в results.csv");
    }

    public static String analyzeReview(String review, StanfordCoreNLP pipeline) {
        review = review.replace("<br />", " ").replace("<br/>", " ").replace("<br>", " ");
        if (review.isBlank()) {
            return "neutral";
        }

        CoreDocument document = new CoreDocument(review);
        pipeline.annotate(document);

        int positive = 0;
        int negative = 0;
        int neutral = 0;

        for (CoreSentence sentence : document.sentences()) {
            String sentiment = sentence.sentiment();

            if (sentiment.equalsIgnoreCase("Positive") ||
                    sentiment.equalsIgnoreCase("Very positive")) {
                positive++;
            } else if (sentiment.equalsIgnoreCase("Negative") ||
                    sentiment.equalsIgnoreCase("Very negative")) {
                negative++;
            } else {
                neutral++;
            }
        }

        return getResult(positive, negative, neutral);
    }

    public static String getResult(int positive, int negative, int neutral) {
        if (positive > negative && positive > neutral) {
            return "positive";
        } else if (negative > positive && negative > neutral) {
            return "negative";
        } else {
            return "neutral";
        }
    }
}
