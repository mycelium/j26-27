package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public class App {
    public static void main(String[] args) throws IOException {
        int limit = args.length > 0 ? Integer.parseInt(args[0]) : Integer.MAX_VALUE;
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);

        try (BufferedReader reader = Files.newBufferedReader(Path.of("dataset/IMDB Dataset.csv"));
             BufferedWriter writer = Files.newBufferedWriter(Path.of("results.csv"))) {
            reader.readLine();
            writer.write("review,orig,predict");
            writer.newLine();

            String line;
            for (int i = 0; i < limit && (line = reader.readLine()) != null; i++) {
                String review = line.substring(0, line.lastIndexOf(','));
                if (review.startsWith("\"")) {
                    review = review.substring(1, review.length() - 1).replace("\"\"", "\"");
                }
                review = review.replace("<br />", " ");

                List<CoreMap> sentences = pipeline.process(review).get(CoreAnnotations.SentencesAnnotation.class);

                int sum = 0;
                for (CoreMap sentence : sentences) {
                    sum += RNNCoreAnnotations.getPredictedClass(sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class));
                }
                double average = (double) sum / sentences.size();
                String predict = average <= 1.7 ? "negative" : average >= 2.11 ? "positive" : "neutral";

                writer.write(line + "," + predict);
                writer.newLine();
            }
        }
    }
}
