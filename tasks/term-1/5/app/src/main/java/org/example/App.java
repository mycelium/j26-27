package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

public class App {

    public static void main(String[] args) {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize, ssplit, parse, sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);
        String csvFileName = "IMDB Dataset.csv";
        List<String> lines;
        try {
            InputStream inputStream = App.class.getClassLoader().getResourceAsStream(csvFileName);
            if (inputStream == null) {
                System.err.println("Ошибка: Файл не найден в resources: " + csvFileName);
                return;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                lines = reader.lines().toList();
            }
        } catch (Exception e) {
            System.err.println("Ошибка при чтении файла: " + e.getMessage());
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
            System.out.println("Аргумент не передан. По умолчанию обрабатываем первые 10 отзывов.");
        }
        int linesToProcess;
        if (limit <= 0) {
            linesToProcess = limit + 1;
        } else {
            linesToProcess = Math.min(lines.size(), limit + 1);
        }
        System.out.println("Запущен анализ первых " + limit + " отзывов.");
        for (int i = 1; i < linesToProcess; i++) {
            String line = lines.get(i);
            String[] parts = line.split(",", 2);
            if (parts.length < 2) continue;
            String reviewText = parts[0].replaceAll("^\"|\"$", "");
            reviewText = reviewText.replaceAll("([.!?])([A-Za-z])", "$1 $2");
            reviewText = reviewText.replaceAll("\\s+", " ").trim();
            String overallSentiment = analyzeReview(pipeline, reviewText);
            String preview = reviewText.substring(0, Math.min(100, reviewText.length()));
            System.out.println("Отзыв (фрагмент): " + preview + "...");
            System.out.println("Оценка: " + overallSentiment);
            System.out.println("");
        }
        System.out.println("Анализ завершен!");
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
            if (sentiment == null) continue;
            validSentences++;
            sentiment = sentiment.toLowerCase();
            switch (sentiment) {
                case "very positive":
                    score += 2;
                    break;
                case "positive":
                    score += 1;
                    break;
                case "negative":
                    score -= 1;
                    break;
                case "very negative":
                    score -= 2;
                    break;
            }
        }
        if (validSentences == 0) return "neutral";
        double averageScore = (double) score / validSentences;
        if (averageScore > 0.05) {
            return "positive";
        } else if (averageScore < -0.05) {
            return "negative";
        } else {
            return "neutral";
        }
    }
}