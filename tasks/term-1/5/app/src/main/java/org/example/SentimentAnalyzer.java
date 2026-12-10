package org.example;

import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.Annotation;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.trees.Tree;
import edu.stanford.nlp.util.CoreMap;

import java.util.List;
import java.util.Properties;

final class SentimentAnalyzer {
    private final StanfordCoreNLP pipeline;

    SentimentAnalyzer() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,parse,sentiment");
        properties.setProperty("parse.maxlen", "80");
        pipeline = new StanfordCoreNLP(properties);
    }

    Sentiment classify(String review) {
        if (review == null || review.isBlank()) {
            return Sentiment.NEUTRAL;
        }

        Annotation annotation = new Annotation(review);
        pipeline.annotate(annotation);
        List<CoreMap> sentences = annotation.get(CoreAnnotations.SentencesAnnotation.class);
        if (sentences == null || sentences.isEmpty()) {
            return Sentiment.NEUTRAL;
        }

        int totalScore = 0;
        int sentenceCount = 0;
        for (CoreMap sentence : sentences) {
            Tree tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
            if (tree != null) {
                totalScore += RNNCoreAnnotations.getPredictedClass(tree);
                sentenceCount++;
            }
        }

        if (sentenceCount == 0) {
            return Sentiment.NEUTRAL;
        }
        return fromAverageScore((double) totalScore / sentenceCount);
    }

    static Sentiment fromAverageScore(double score) {
        if (score < 1.5) {
            return Sentiment.NEGATIVE;
        }
        if (score > 2.5) {
            return Sentiment.POSITIVE;
        }
        return Sentiment.NEUTRAL;
    }

    enum Sentiment {
        NEGATIVE,
        NEUTRAL,
        POSITIVE
    }
}
