package sycheva.sentiment;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @BeforeAll
    static void setUp() {
        App.pipeline = App.createPipeline();   
    }

    @Test
    void positiveReview() {
        assertEquals("Positive",
                App.analyzeReview("This movie was wonderful. I loved every minute of it."));
    }

    @Test
    void negativeReview() {
        assertEquals("Negative",
                App.analyzeReview("This film was terrible and boring. I hated it."));
    }

    @Test
    void emptyReviewIsNeutral() {
        assertEquals("Neutral", App.analyzeReview(""));
    }
}