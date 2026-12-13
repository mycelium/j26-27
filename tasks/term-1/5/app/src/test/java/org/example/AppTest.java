package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    @Test
    void positiveReview() {
        assertEquals("positive", App.getResult(3, 1, 0));
    }

    @Test
    void negativeReview() {
        assertEquals("negative", App.getResult(1, 3, 0));
    }

    @Test
    void neutralReview() {
        assertEquals("neutral", App.getResult(1, 0, 3));
    }

    @Test
    void equalVotes() {
        assertEquals("neutral", App.getResult(2, 2, 0));
    }
}
