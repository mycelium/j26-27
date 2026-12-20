
package org.example;

import edu.stanford.nlp.pipeline.*;
import edu.stanford.nlp.ling.CoreAnnotations;
import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.sentiment.SentimentCoreAnnotations;
import edu.stanford.nlp.util.CoreMap;

import java.util.Properties;

public class SentimentAnalyzer {

    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties props = new Properties();

        props.setProperty("annotators",
                "tokenize,ssplit,pos,parse,sentiment");

        pipeline = new StanfordCoreNLP(props);
    }

    public String analyze(String review) {
        String text = review.replaceAll("<[^>]+>", " ")
                            .replaceAll("\\s+", " ")
                            .trim();

        if (text.isEmpty()) {
            return "neutral";
        }

        Annotation document = new Annotation(text);
        pipeline.annotate(document);

        double weightedScore = 0;
        int totalWeight = 0;

        for (CoreMap sentence :
                document.get(CoreAnnotations.SentencesAnnotation.class)) {

            int score = RNNCoreAnnotations.getPredictedClass(
                    sentence.get(
                        SentimentCoreAnnotations.SentimentAnnotatedTree.class
                    )
            );

            int weight = sentence.get(
                    CoreAnnotations.TokensAnnotation.class
            ).size();

            weightedScore += (score - 2) * weight;
            totalWeight += weight;
        }

        if (totalWeight == 0) {
            return "neutral";
        }

        double average = weightedScore / totalWeight;

        if (average > 0.3) {
            return "positive";
        }

        if (average < -0.3) {
            return "negative";
        }

        return "neutral";
    }
}
