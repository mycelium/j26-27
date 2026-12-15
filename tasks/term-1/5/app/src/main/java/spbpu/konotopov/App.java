package spbpu.konotopov;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Укажи путь к CSV и, при необходимости, лимит отзывов.");
            return;
        }

        int limit = Integer.MAX_VALUE;
        if (args.length == 2) {
            try {
                limit = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Лимит должен быть целым числом.");
                return;
            }

            if (limit < 1) {
                System.err.println("Лимит должен быть больше нуля.");
                return;
            }
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (var reader = Files.newBufferedReader(Path.of(args[0]));
             var reviews = format.parse(reader)) {
            Properties properties = new Properties();
            properties.setProperty("annotators", "tokenize,ssplit,pos,lemma,parse,sentiment");
            StanfordCoreNLP pipeline = new StanfordCoreNLP(properties);

            int number = 1;
            for (CSVRecord record : reviews) {
                String review = record.get("review").replace("<br />", " ");
                CoreDocument document = pipeline.processToCoreDocument(review);
                List<String> sentiments = document.sentences().stream()
                        .map(CoreSentence::sentiment)
                        .toList();
                System.out.println(number + " " + classifyReview(sentiments));

                if (number == limit) {
                    break;
                }
                number++;
            }
        }
    }

    static String classifyReview(List<String> sentiments) {
        int score = 0;

        for (String sentiment : sentiments) {
            score += switch (sentiment) {
                case "Very negative" -> -2;
                case "Negative" -> -1;
                case "Neutral" -> 0;
                case "Positive" -> 1;
                case "Very positive" -> 2;
                default -> throw new IllegalStateException("Неизвестная метка: " + sentiment);
            };
        }

        if (score > 0) return "positive";
        if (score < 0) return "negative";
        return "neutral";
    }
}
