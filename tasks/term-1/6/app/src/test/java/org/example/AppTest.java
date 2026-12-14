package org.example;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class AppTest {
    @Test
    public void classA() {
        assertEquals('A', App.classify(3, 3));
    }

    @Test
    public void classB() {
        assertEquals('B', App.classify(8, 2));
    }

    @Test
    public void classC() {
        assertEquals('C', App.classify(5, 7));
    }

    @Test
    public void majorityWins() {
        assertEquals('A', App.classify(4.5, 4));
    }

    @Test
    public void differentLabels() {
        assertEquals('C', App.classify(5, 4));
    }
}