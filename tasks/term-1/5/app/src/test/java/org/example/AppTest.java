package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {

    @Test
    void testToLabel() {
        assertEquals("positive", App.toLabel(1.0));
        assertEquals("negative", App.toLabel(-1.0));
        assertEquals("neutral", App.toLabel(0.0));
        assertEquals("neutral", App.toLabel(0.25));
        assertEquals("positive", App.toLabel(0.5));
        assertEquals("negative", App.toLabel(-0.5));
    }
}
