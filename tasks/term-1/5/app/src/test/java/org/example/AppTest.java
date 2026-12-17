package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    private static final SentimentAnalyzer analyzer = new SentimentAnalyzer();

    @Test
    void positiveReview() {
        assertEquals("positive", analyzer.analyze("This movie was excellent!"));
    }

    @Test
    void negativeReview() {
        assertEquals("negative", analyzer.analyze("This movie was terrible."));
    }

    @Test
    void neutralReview() {
        assertEquals("neutral", analyzer.analyze("The movie is two hours long."));
    }

    @Test
    void emptyReview() {
        assertEquals("neutral", analyzer.analyze(" <br /> "));
    }
}
