package org.example;

import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;

import java.util.Properties;

public class SentimentAnalyzer {
    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        properties.setProperty("parse.maxlen", "100");
        pipeline = new StanfordCoreNLP(properties);
    }

    public String analyze(String review) {
        String text = review.replaceAll("(?i)<br\\s*/?>", " ").strip();
        if (text.isEmpty()) {
            return "neutral";
        }

        CoreDocument document = new CoreDocument(text);
        pipeline.annotate(document);

        int score = 0;
        for (CoreSentence sentence : document.sentences()) {
            int sentiment = RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree());
            score += sentiment - 2;
        }

        if (score > 0) {
            return "positive";
        }
        if (score < 0) {
            return "negative";
        }
        return "neutral";
    }
}
