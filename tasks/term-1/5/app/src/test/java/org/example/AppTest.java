
package org.example;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {

    private static SentimentAnalyzer analyzer;

    @BeforeAll
    static void init() {
        analyzer = new SentimentAnalyzer();
    }

    @Test
    void positiveReview() {
        assertEquals("positive",
                analyzer.analyze("I absolutely loved this wonderful movie."));
    }

    @Test
    void negativeReview() {
        assertEquals("negative",
                analyzer.analyze("This movie was absolutely terrible."));
    }

    @Test
    void emptyReview() {
        assertEquals("neutral", analyzer.analyze(""));
    }
}