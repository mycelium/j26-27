package org.example;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentimentAnalysisTest {
    private static SentimentAnalysis analyzer;

    @BeforeAll
    static void loadModel() {
        analyzer = new SentimentAnalysis();
    }

    @Test
    void recognizesAllThreeLabels() {
        assertEquals("positive", analyzer.analyzeReview("I absolutely loved this wonderful movie!"));
        assertEquals("negative", analyzer.analyzeReview("This was a terrible, painfully boring movie."));
        assertEquals("neutral", analyzer.analyzeReview("The film was released in 2010."));
    }

    @Test
    void treatsBreaksWithoutTextAsNeutral() {
        assertEquals("neutral", analyzer.analyzeReview(" <br /><BR> \n"));
    }
}
