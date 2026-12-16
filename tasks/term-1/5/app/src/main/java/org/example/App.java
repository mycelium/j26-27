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

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

public class App {
    private final StanfordCoreNLP pipeline;

    public App() {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        props.setProperty("quiet", "true");
        pipeline = new StanfordCoreNLP(props);
    }

    public String analyze(String review) {
        if (review == null) return "neutral";
        String text = review.replaceAll("(?i)<br\\s*/?>", " ").replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) return "neutral";

        Annotation doc = new Annotation(text);
        pipeline.annotate(doc);
        List<CoreMap> sentences = doc.get(CoreAnnotations.SentencesAnnotation.class);

        double score = 0;
        int words = 0;

        for (CoreMap sentence : sentences) {
            Tree tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
            if (tree != null) {
                int count = sentence.get(CoreAnnotations.TokensAnnotation.class).size();
                score += RNNCoreAnnotations.getPredictedClass(tree) * count;
                words += count;
            }
        }
        return words == 0 ? "neutral" : classify(score / words);
    }

    static String classify(double avg) {
        if (avg <= 1.5) return "negative";
        if (avg >= 2.5) return "positive";
        return "neutral";
    }

    public static void main(String[] args) throws IOException, CsvValidationException {
        if (args.length < 1 || args.length > 3) {
            System.out.println("Usage: ./gradlew :app:run --args=\"[path to file] [limit] [output file]\"");
            return;
        }

        Path input = Path.of(args[0]);
        int limit = Integer.MAX_VALUE;
        Path output = null;

        if (args.length == 2) {
            if (args[1].matches("\\d+")) {
                limit = Integer.parseInt(args[1]);
            } else {
                output = Path.of(args[1]);
            }
        } else if (args.length == 3) {
            limit = Integer.parseInt(args[1]);
            output = Path.of(args[2]);
        }

        if (limit < 1) throw new IllegalArgumentException("Limit must be positive.");

        App analyzer = new App();
        int total = 0;
        int correct = 0;

        try (CSVReader reader = new CSVReader(Files.newBufferedReader(input, StandardCharsets.UTF_8));
             BufferedWriter writer = output == null ? null : Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {

            String[] header = reader.readNext();
            if (header == null) throw new IOException("Dataset is empty.");

            List<String> cols = Arrays.asList(header);
            int reviewCol = cols.indexOf("review");
            int sentimentCol = cols.indexOf("sentiment");
            if (reviewCol < 0 || sentimentCol < 0) {
                throw new IOException("CSV must contain 'review' and 'sentiment' columns.");
            }

            if (writer != null) {
                writer.write("id,real,predicted\n");
            }

            String[] row;
            while (total < limit && (row = reader.readNext()) != null) {
                if (row.length <= Math.max(reviewCol, sentimentCol)) continue;

                String real = row[sentimentCol].trim();
                String predicted = analyzer.analyze(row[reviewCol]);
                total++;

                System.out.printf("%d: real = %s, predicted = %s%n", total, real, predicted);

                if (writer != null) {
                    writer.write(total + "," + real + "," + predicted + "\n");
                }

                if (real.equalsIgnoreCase(predicted)) {
                    correct++;
                }
            }
        }

        if (total > 0) {
            System.out.printf("%nTotal: %d, Correct: %d, Accuracy: %.2f%%%n",
                    total, correct, 100.0 * correct / total);
        }
    }
}
