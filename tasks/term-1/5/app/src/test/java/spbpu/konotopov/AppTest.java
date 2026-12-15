package spbpu.konotopov;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    @Test
    void veryPositiveOutweighsNegative() {
        assertEquals("positive", App.classifyReview(List.of("Very positive", "Negative")));
    }

    @Test
    void veryNegativeOutweighsPositive() {
        assertEquals("negative", App.classifyReview(List.of("Very negative", "Positive")));
    }

    @Test
    void oppositeSentimentsCancelOut() {
        assertEquals("neutral", App.classifyReview(List.of("Positive", "Negative")));
    }

    @Test
    void neutralSentenceGivesNeutralReview() {
        assertEquals("neutral", App.classifyReview(List.of("Neutral")));
    }
}
