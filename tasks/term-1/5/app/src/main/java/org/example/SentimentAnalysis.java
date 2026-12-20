package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class SentimentAnalysis {
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 2) {
            System.out.println("Укажите путь к CSV и при необходимости лимит отзывов");
            return;
        }

        Path input = Path.of(args[0]);
        Path output = input.resolveSibling(input.getFileName() + ".results.csv");
        int limit = args.length == 2 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
        if (limit < 1) throw new IllegalArgumentException("Лимит должен быть положительным");

        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);

        try (BufferedReader reader = Files.newBufferedReader(input);
             BufferedWriter writer = Files.newBufferedWriter(output)) {
            reader.readLine();
            writer.write("review,sentiment,prediction");
            writer.newLine();

            String line;
            for (int i = 0; i < limit && (line = reader.readLine()) != null; i++) {
                // В IMDB последняя запятая отделяет исходную оценку от текста.
                int separator = line.lastIndexOf(',');
                String original = line.substring(separator + 1);
                String review = line.substring(0, separator);
                if (review.startsWith("\"") && review.endsWith("\"")) {
                    review = review.substring(1, review.length() - 1).replace("\"\"", "\"");
                }
                review = review.replace("<br />", " ");

                // Оценка каждого предложения лежит в диапазоне от 0 до 4.
                CoreDocument document = pipeline.processToCoreDocument(review);
                int sum = 0;
                for (CoreSentence sentence : document.sentences()) {
                    sum += RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree());
                }
                int count = document.sentences().size();
                long score = count == 0 ? 2 : Math.round((double) sum / count);
                String result = score < 2 ? "negative" : score > 2 ? "positive" : "neutral";

                // Сохраняем исходную строку вместе с кавычками и запятыми.
                writer.write(line + "," + result);
                writer.newLine();
                System.out.printf("Review %d: %s (original: %s)%n", i + 1, result, original);
            }
        }
        System.out.println("Результаты: " + output);
    }
}
