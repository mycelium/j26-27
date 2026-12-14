package starkova.sentiment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AppTest {
    @Test
    void classifiesPositiveReview() {
        App app = new App();
        assertEquals("positive", app.classify("I loved this movie."));
    }
}
