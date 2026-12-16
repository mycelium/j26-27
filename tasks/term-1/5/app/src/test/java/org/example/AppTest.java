package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testClassify() {
        assertEquals("negative", App.classify(1.0));
        assertEquals("negative", App.classify(1.5));
        assertEquals("neutral", App.classify(2.0));
        assertEquals("positive", App.classify(2.5));
        assertEquals("positive", App.classify(3.5));
    }

    @Test
    void testAnalyze() {
        App app = new App();
        assertEquals("positive", app.analyze("This movie was wonderful and brilliant!"));
        assertEquals("negative", app.analyze("Terrible film, complete waste of time."));
        assertEquals("neutral", app.analyze(""));
        assertEquals("neutral", app.analyze(null));
    }
}
