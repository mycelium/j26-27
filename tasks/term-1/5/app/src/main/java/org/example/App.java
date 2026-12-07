package org.example;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.trees.Tree;
import edu.stanford.nlp.util.CoreMap;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

public class App {
    private final StanfordCoreNLP pipeline;

    public App(){
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        pipeline = new StanfordCoreNLP(properties);
    }

    String analyze(String review){
        String text = review.replaceAll("(?i)<br\\s*/?>", " ").replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) return "neutral";

        Annotation annotation = new Annotation(text);
        pipeline.annotate(annotation);
        List<CoreMap> sentences = annotation.get(CoreAnnotations.SentencesAnnotation.class);
        double weightedScore = 0;
        int totalWords = 0;

        // Учитываем оценку каждого предложения пропорционально его длине.
        for (CoreMap sentence : sentences){
            Tree tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
            if (tree != null){
                int words = sentence.get(CoreAnnotations.TokensAnnotation.class).size();
                weightedScore += RNNCoreAnnotations.getPredictedClass(tree) * words;
                totalWords += words;
            }
        }
        return totalWords == 0 ? "neutral" : classify(weightedScore / totalWords);
    }

    // По средней оценке CoreNLP выбираем одну из трех категорий.
    static String classify(double average){
        if (average <= 1.8) return "negative";
        if (average >= 2.2) return "positive";
        return "neutral";
    }

    public static void main(String[] args) throws IOException, CsvValidationException{
        if (args.length < 1 || args.length > 2){
            System.out.println("Usage: ./gradlew :app:run --args=\"IMDB Dataset.csv [limit]\"");
            return;
        }

        Path input = Path.of(args[0]);
        int limit = args.length == 2 ? Integer.parseInt(args[1]) : Integer.MAX_VALUE;
        if (limit < 1) throw new IllegalArgumentException("Limit must be positive.");

        App app = new App();
        int processed = 0;

        try (CSVReader reader = new CSVReader(Files.newBufferedReader(input, StandardCharsets.UTF_8))){
            String[] header = reader.readNext();
            if (header == null) throw new IOException("Dataset is empty.");
            List<String> columns = Arrays.asList(header);
            int reviewColumn = columns.indexOf("review");
            int sentimentColumn = columns.indexOf("sentiment");
            if (reviewColumn < 0 || sentimentColumn < 0){
                throw new IOException("CSV must contain 'review' and 'sentiment' columns.");
            }

            String[] row;
            while (processed < limit && (row = reader.readNext()) != null){
                String predicted = app.analyze(row[reviewColumn]);
                processed++;
                System.out.printf("%d: %s%n", processed, predicted);
            }
        }
    }
}
