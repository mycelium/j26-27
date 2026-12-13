package org.example;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testScore() {
        assertEquals(0, App.score("Very negative"));
        assertEquals(1, App.score("Negative"));
        assertEquals(2, App.score("Neutral"));
        assertEquals(3, App.score("Positive"));
        assertEquals(4, App.score("Very positive"));
    }

    @Test
    void testRating() {
        assertEquals("positive", App.rating(Arrays.asList(3, 4, 2)));
        assertEquals("negative", App.rating(Arrays.asList(1, 0, 2)));
        assertEquals("neutral", App.rating(Arrays.asList(3, 1)));
    }

    @Test
    void testNoSentences() {
        assertEquals("neutral", App.rating(Collections.emptyList()));
    }
}
