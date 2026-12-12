package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    @Test
    void mapsAverageScoreToLabel() {
        assertEquals(SentimentAnalyzer.Label.NEGATIVE, SentimentAnalyzer.toLabel(0.9));
        assertEquals(SentimentAnalyzer.Label.NEUTRAL, SentimentAnalyzer.toLabel(2.0));
        assertEquals(SentimentAnalyzer.Label.POSITIVE, SentimentAnalyzer.toLabel(3.1));
    }

    @Test
    void removesHtmlFromReviews() {
        assertEquals("Great movie. Loved it", SentimentAnalyzer.clean("Great movie.<br /><br />Loved it"));
    }
}
