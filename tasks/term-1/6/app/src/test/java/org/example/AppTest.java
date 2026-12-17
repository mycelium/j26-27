
package org.example;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.Assert.assertTrue;

public class AppTest {

    @Test
    public void classificationProducesExpectedResult() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;

        try {
            System.setOut(new PrintStream(output));

            App.main(new String[0]);

            String result = output.toString();

            assertTrue(result.contains("Total points: 90"));
            assertTrue(result.contains("Number of neighbors: 5"));
            assertTrue(result.contains("Nearest neighbors:"));
            assertTrue(result.contains("Class A: 0"));
            assertTrue(result.contains("Class B: 2"));
            assertTrue(result.contains("Class C: 3"));
            assertTrue(result.contains("Predicted class: C"));
            assertTrue(result.contains("Graph saved to:"));

        } finally {
            System.setOut(originalOut);
        }
    }
}
