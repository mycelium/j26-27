package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import org.apache.commons.csv.CSVFormat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.io.IOException;

public class App {
    public static void main(String[] args) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(properties);
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (var reader = Files.newBufferedReader(Path.of(args[0]));
             var records = format.parse(reader)) {
            for (var record : records) {
                CoreDocument review = new CoreDocument(record.get("review").replace("<br />", " "));
                pipeline.annotate(review);
                int sum = 0;
                for (var sentence : review.sentences()) {
                    var tree = sentence.coreMap().get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
                    sum += RNNCoreAnnotations.getPredictedClass(tree);
                }
                int count = review.sentences().size();
                long score = count == 0 ? 2 : Math.round((double) sum / count);
                String label = score < 2 ? "negative" : score > 2 ? "positive" : "neutral";
                System.out.println(record.getRecordNumber() + "," + label);
            }
        }
    }
}
