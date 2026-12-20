package org.demakov.analysis;

import java.util.Properties;
import java.util.regex.Pattern;

import edu.stanford.nlp.neural.rnn.RNNCoreAnnotations;
import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.demakov.model.Sentiment;

public class SentimentAnalyzer {
    private static final Pattern LINE_BREAK = Pattern.compile("<br\\s*/?>", Pattern.CASE_INSENSITIVE);
    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties properties = new Properties();
        properties.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        pipeline = new StanfordCoreNLP(properties);
    }

    public Sentiment analyze(String text) {
        String cleanedText = LINE_BREAK.matcher(text).replaceAll(" ");
        if (cleanedText.isBlank()) {
            return Sentiment.NEUTRAL;
        }

        CoreDocument document = new CoreDocument(cleanedText);
        pipeline.annotate(document);

        int score = 0;
        for (CoreSentence sentence : document.sentences()) {
            // CoreNLP numbers the five classes from 0 to 4, with neutral at 2.
            score += RNNCoreAnnotations.getPredictedClass(sentence.sentimentTree()) - 2;
        }

        if (score > 0) {
            return Sentiment.POSITIVE;
        }
        if (score < 0) {
            return Sentiment.NEGATIVE;
        }
        return Sentiment.NEUTRAL;
    }
}
