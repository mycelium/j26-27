package org.example;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreSentence;
import edu.stanford.nlp.pipeline.StanfordCoreNLP;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// This is the only class that uses Stanford CoreNLP.
public class SentimentAnalyzer {

    // The parser is very slow on very long sentences, so we skip the sentences
    // that have more than this number of words.
    private static final int MAX_WORDS = 80;

    private final StanfordCoreNLP pipeline;

    public SentimentAnalyzer() {
        Properties props = new Properties();

        // The steps of CoreNLP, one after another. The sentiment step needs
        // the part of speech (pos) and the parse tree (parse) of the sentence.
        props.setProperty("annotators", "tokenize,ssplit,pos,parse,sentiment");
        props.setProperty("parse.maxlen", String.valueOf(MAX_WORDS));

        // The models are loaded here, it takes some time.
        pipeline = new StanfordCoreNLP(props);
    }

    // Gives one number for every sentence of the text: from -2 (very negative)
    // to +2 (very positive). See the class Rating.
    public List<Integer> sentenceScores(String text) {
        CoreDocument document = new CoreDocument(text);
        pipeline.annotate(document);

        List<Integer> scores = new ArrayList<>();

        List<CoreSentence> sentences = document.sentences();
        if (sentences == null) {
            return scores; // there was no text
        }

        for (CoreSentence sentence : sentences) {
            if (sentence.tokens().size() > MAX_WORDS) {
                continue; // too long, the parser did not read it
            }
            scores.add(Rating.scoreOf(sentence.sentiment()));
        }
        return scores;
    }
}
