package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Properties;

public class App {

    public static String normalizeSentiment(String sentiment) {
        switch (sentiment) {
            case "Very positive":
            case "Positive":
                return "positive";

            case "Very negative":
            case "Negative":
                return "negative";

            default:
                return "neutral";
        }
    }

    public static String analyzeSentiment(StanfordCoreNLP pipeline, String text) {
        Annotation annotation = new Annotation(text);

        pipeline.annotate(annotation);

        List<CoreMap> sentences = annotation.get(CoreAnnotations.SentencesAnnotation.class);

        int positive = 0;
        int negative = 0;
        int neutral = 0;

        for (CoreMap sentence : sentences) {
            String sentiment =
                    sentence.get(
                            SentimentCoreAnnotations.SentimentClass.class);

            String result = normalizeSentiment(sentiment);

            switch (result) {
                case "positive":
                    positive++;
                    break;

                case "negative":
                    negative++;
                    break;

                default:
                    neutral++;
                    break;
            }
        }

        return getReviewSentiment(positive, negative, neutral);
    }

    public static String getReviewSentiment(int positive, int negative, int neutral) {
        if (positive > negative && positive > neutral) {
            return "positive";
        }

        if (negative > positive && negative > neutral) {
            return "negative";
        }

        return "neutral";
    }

    public static String getReview(String line) {
        int separator = line.lastIndexOf(',');
        String review = line.substring(0, separator);

        if (review.startsWith("\"") && review.endsWith("\"")) {
            review = review.substring(1, review.length() - 1);
            review = review.replace("\"\"", "\"");
        }

        return review.replace("<br />", " ");
    }

    public static String getDatasetSentiment(String line) {
        return line.substring(line.lastIndexOf(',') + 1);
    }

    public static String escapeCsv(String text) {
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    public static void main(String[] args) throws IOException {
        int limit = 0;
        if (args.length > 0) {
            limit = Integer.parseInt(args[0]);
            if (limit <= 0) {
                throw new IllegalArgumentException("Review limit must be positive");
            }
        }

        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(properties);

        int count = 0;
        int matches = 0;
        int neutralCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader("data/IMDB Dataset.csv"));
             BufferedWriter writer = new BufferedWriter(new FileWriter("results.csv"))) {

            reader.readLine();
            writer.write("review,predicted,dataset");
            writer.newLine();

            String line;
            while ((limit == 0 || count < limit) && (line = reader.readLine()) != null) {
                String review = getReview(line);
                String predicted = analyzeSentiment(pipeline, review);
                String dataset = getDatasetSentiment(line);

                writer.write(escapeCsv(review) + "," + predicted + "," + dataset);
                writer.newLine();
                count++;
                if (predicted.equals(dataset)) {
                    matches++;
                }
                
                if (predicted.equals("neutral")) {
                    neutralCount++;
                }

                System.out.println("Review " + count + ": CoreNLP = " + predicted
                        + ", Dataset = " + dataset);
            }
        }

        System.out.println("Reviews: " + count);
        System.out.println("Neutral: " + neutralCount);
        System.out.println("Matches: " + matches);
        if (count > 0) {
            System.out.printf("Match rate: %.2f%%%n", 100.0 * matches / count);
        }
        System.out.println("Saved to results.csv");
    }
}
