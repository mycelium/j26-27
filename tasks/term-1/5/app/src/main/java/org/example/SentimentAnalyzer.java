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

/**
 * Review-level sentiment on top of Stanford CoreNLP.
 *
 * CoreNLP scores every SENTENCE on a 0..4 scale
 * (0 = very negative, 1 = negative, 2 = neutral, 3 = positive, 4 = very positive).
 * A review is a bunch of sentences, so we average the sentence scores
 * and map the average to positive / negative / neutral.
 */
public class SentimentAnalyzer {

    public enum Label {
        POSITIVE, NEGATIVE, NEUTRAL;

        @Override
        public String toString() {
            return name().toLowerCase();
        }
    }

    public static final class Result {
        public final Label label;
        public final double score;

        Result(Label label, double score) {
            this.label = label;
            this.score = score;
        }
    }

    /** Average sentence score below this -> negative. */
    static final double NEGATIVE_BELOW = 1.8;
    /** Average sentence score above this -> positive. */
    static final double POSITIVE_ABOVE = 2.2;

    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize, ssplit, parse, sentiment");
        // the sentiment model works on binarized parse trees
        props.setProperty("parse.binaryTrees", "true");
        pipeline = new StanfordCoreNLP(props);
    }

    /** Thread-safe: the same analyzer can be used from several threads. */
    public Result analyze(String review) {
        String text = clean(review);
        if (text.isEmpty()) {
            return new Result(Label.NEUTRAL, 2.0);
        }

        Annotation document = new Annotation(text);
        pipeline.annotate(document);

        List<CoreMap> sentences = document.get(CoreAnnotations.SentencesAnnotation.class);
        double sum = 0;
        int count = 0;
        if (sentences != null) {
            for (CoreMap sentence : sentences) {
                Tree tree = sentence.get(SentimentCoreAnnotations.SentimentAnnotatedTree.class);
                if (tree == null) {
                    continue;
                }
                sum += RNNCoreAnnotations.getPredictedClass(tree);
                count++;
            }
        }

        double average = count == 0 ? 2.0 : sum / count;
        return new Result(toLabel(average), average);
    }

    static Label toLabel(double averageScore) {
        if (averageScore < NEGATIVE_BELOW) {
            return Label.NEGATIVE;
        }
        if (averageScore > POSITIVE_ABOVE) {
            return Label.POSITIVE;
        }
        return Label.NEUTRAL;
    }

    /** IMDB reviews contain HTML like "<br /><br />" - remove it before parsing. */
    static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }
}
