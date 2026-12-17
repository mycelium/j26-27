package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {

    @Test
    void negativeSentiment() {
        assertEquals("negative", App.getSentiment(0.0));
        assertEquals("negative", App.getSentiment(1.0));
    }

    @Test
    void neutralSentiment() {
        assertEquals("neutral", App.getSentiment(1.5));
        assertEquals("neutral", App.getSentiment(2.0));
        assertEquals("neutral", App.getSentiment(2.5));
    }

    @Test
    void positiveSentiment() {
        assertEquals("positive", App.getSentiment(3.0));
        assertEquals("positive", App.getSentiment(4.0));
    }
}