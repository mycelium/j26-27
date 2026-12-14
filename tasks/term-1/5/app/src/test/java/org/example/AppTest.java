package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    @Test
    void reviewWithoutQuotes() {
        String line = "Great movie,positive";
        assertEquals("Great movie", App.getReview(line));
        assertEquals("positive", App.getDatasetSentiment(line));
    }

    @Test
    void reviewWithCommaAndQuotes() {
        String line = "\"Slow, \"\"funny\"\"<br />film\",negative";
        assertEquals("Slow, \"funny\" film", App.getReview(line));
        assertEquals("negative", App.getDatasetSentiment(line));
        assertEquals("\"Slow, \"\"funny\"\" film\"", App.escapeCsv(App.getReview(line)));
    }

    @Test
    void normalizeLabels() {
        assertEquals("positive", App.normalizeSentiment("Very positive"));
        assertEquals("negative", App.normalizeSentiment("Very negative"));
        assertEquals("neutral", App.normalizeSentiment("Neutral"));
    }

    @Test
    void mostFrequentLabelWins() {
        assertEquals("positive", App.getReviewSentiment(3, 2, 1));
        assertEquals("negative", App.getReviewSentiment(1, 3, 2));
        assertEquals("neutral", App.getReviewSentiment(1, 2, 3));
    }

    @Test
    void tieOrNoSentencesIsNeutral() {
        assertEquals("neutral", App.getReviewSentiment(2, 2, 0));
        assertEquals("neutral", App.getReviewSentiment(0, 0, 0));
    }
}
