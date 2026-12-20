package org.example;

import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;

import java.util.Properties;

final class SentimentAnalyzer {
    private final StanfordCoreNLP pipeline;

    SentimentAnalyzer() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        properties.setProperty("ssplit.newlineIsSentenceBreak", "always");
        properties.setProperty("parse.maxlen", "100");
        pipeline = new StanfordCoreNLP(properties);
    }

    String analyze(String review) {
        String text = review.replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("<[^>]+>", " ");
        if (text.isBlank()) {
            return "neutral";
        }

        // Сдвигаем шкалу CoreNLP с [0, 4] на [-2, 2], чтобы нейтральные предложения не меняли сумму.
        var sentences = pipeline.processToCoreDocument(text).sentences();
        int score = sentences.stream()
                .mapToInt(sentence -> RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree()) - 2)
                .sum();

        if (score > 0) {
            return "positive";
        }
        if (score < 0) {
            return "negative";
        }
        return "neutral";
    }
}
