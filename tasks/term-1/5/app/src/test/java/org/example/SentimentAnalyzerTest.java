package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentimentAnalyzerTest {
    @Test
    void mapsCoreNlpScoresToThreeSentiments() {
        assertEquals(SentimentAnalyzer.Sentiment.NEGATIVE, SentimentAnalyzer.fromAverageScore(0));
        assertEquals(SentimentAnalyzer.Sentiment.NEGATIVE, SentimentAnalyzer.fromAverageScore(1.4));
        assertEquals(SentimentAnalyzer.Sentiment.NEUTRAL, SentimentAnalyzer.fromAverageScore(2));
        assertEquals(SentimentAnalyzer.Sentiment.POSITIVE, SentimentAnalyzer.fromAverageScore(2.6));
        assertEquals(SentimentAnalyzer.Sentiment.POSITIVE, SentimentAnalyzer.fromAverageScore(4));
    }
}
