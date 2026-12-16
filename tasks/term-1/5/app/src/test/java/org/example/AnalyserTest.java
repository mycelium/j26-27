package org.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnalyserTest {
    @Test void parsesQuotesAndHtml() {
        Review r = Analyser.parseLine("\"Good \"\"film\"\".<br /><br />Nice\",positive");
        assertEquals("Good \"film\". Nice", r.text());
        assertEquals(Sentiment.POSITIVE, r.mark());
    }

    @Test void splitsGluedSentences() {
        assertEquals("me. I", Analyser.normalizeText("me.I"));
        assertEquals("Wait. what", Analyser.normalizeText("Wait...what"));
    }

    @Test void classifiesWithNeutralBand() {
        assertEquals(Sentiment.POSITIVE, Analyser.classify(List.of(4), 2.0, 0.2));
        assertEquals(Sentiment.NEGATIVE, Analyser.classify(List.of(0), 2.0, 0.2));
        assertEquals(Sentiment.NEUTRAL, Analyser.classify(List.of(2), 2.0, 0.2));
        assertEquals(Sentiment.NEUTRAL, Analyser.classify(List.of(), 2.0, 0.2));
    }

    @Test void findsBoundBetweenClasses() {
        List<ScoredReview> data = List.of(
            new ScoredReview(List.of(3), Sentiment.POSITIVE),
            new ScoredReview(List.of(1), Sentiment.NEGATIVE));
        assertEquals(2.0, Analyser.calcBound(data), 1e-9);
        assertEquals(1.0, Analyser.accuracy(data, 2.0), 1e-9);
    }
}