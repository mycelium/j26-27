package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class App {

    // sentences longer than this are skipped, the parser is too slow on them
    static final int MAX_WORDS = 80;

    // 2 is neutral. if the average is from 1.8 to 2.2 the review is neutral
    static final double NEUTRAL_ZONE = 0.2;

    // CoreNLP gives a name for every sentence, I change it to a number 0..4
    static int score(String sentiment) {
        if (sentiment == null) {
            return 2;
        }
        switch (sentiment) {
            case "Very negative":
                return 0;
            case "Negative":
                return 1;
            case "Positive":
                return 3;
            case "Very positive":
                return 4;
            default:
                return 2; // Neutral
        }
    }

    // rating of the whole review from the scores of its sentences
    static String rating(List<Integer> scores) {
        if (scores.isEmpty()) {
            return "neutral";
        }
        double sum = 0;
        for (int s : scores) {
            sum += s;
        }
        double average = sum / scores.size();

        if (average > 2 + NEUTRAL_ZONE) {
            return "positive";
        }
        if (average < 2 - NEUTRAL_ZONE) {
            return "negative";
        }
        return "neutral";
    }

    static List<Integer> sentenceScores(StanfordCoreNLP pipeline, String text) {
        CoreDocument doc = new CoreDocument(text);
        pipeline.annotate(doc);

        List<Integer> scores = new ArrayList<>();
        for (CoreSentence sentence : doc.sentences()) {
            if (sentence.tokens().size() > MAX_WORDS) {
                continue;
            }
            scores.add(score(sentence.sentiment()));
        }
        return scores;
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1) {
            System.out.println("Usage: gradle run --args=\"<reviews.csv> [number of reviews]\"");
            return;
        }
        String file = args[0];
        int count = Integer.MAX_VALUE; // all reviews if not given
        if (args.length >= 2) {
            count = Integer.parseInt(args[1]);
        }

        Properties props = new Properties();
        props.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        props.setProperty("parse.maxlen", "" + MAX_WORDS);
        System.out.println("Loading CoreNLP...");
        StanfordCoreNLP pipeline = new StanfordCoreNLP(props);

        int positive = 0;
        int negative = 0;
        int neutral = 0;
        int same = 0; // rating is the same as the label in the dataset
        int n = 0;
        long start = System.currentTimeMillis();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        try (Reader in = Files.newBufferedReader(Paths.get(file));
             CSVParser csv = format.parse(in)) {
            for (CSVRecord record : csv) {
                if (n == count) {
                    break;
                }
                n++;

                String text = record.get("review").replace("<br />", " ");
                String label = record.get("sentiment");

                String result = rating(sentenceScores(pipeline, text));
                if (result.equals("positive")) {
                    positive++;
                } else if (result.equals("negative")) {
                    negative++;
                } else {
                    neutral++;
                }
                if (result.equals(label)) {
                    same++;
                }

                String shortText = text.length() > 60 ? text.substring(0, 60) + "..." : text;
                System.out.println(n + ". " + result + " (dataset: " + label + ")  " + shortText);
            }
        }

        long seconds = (System.currentTimeMillis() - start) / 1000;
        System.out.println();
        System.out.println("Reviews: " + n);
        System.out.println("positive: " + positive + ", negative: " + negative + ", neutral: " + neutral);
        System.out.println("Same as dataset: " + same + " of " + n);
        System.out.println("Same as dataset (without neutral): " + same + " of " + (positive + negative));
        System.out.println("Time: " + seconds + " s");
    }
}
