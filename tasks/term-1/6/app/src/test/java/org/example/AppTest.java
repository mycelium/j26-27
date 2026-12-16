package org.example;

import org.junit.Test;
import java.io.File;
import java.io.IOException;
import java.util.List;
import static org.junit.Assert.*;

public class AppTest {

    private final List<App.Point> sampleData = List.of(
            new App.Point(1, 2, "Alpha"), new App.Point(3, 1, "Alpha"),
            new App.Point(9, 10, "Beta"), new App.Point(8, 9, "Beta"),
            new App.Point(-2, -1, "Gamma"), new App.Point(-3, 0, "Gamma")
    );

    @Test
    public void testClassify() {
        assertEquals("Alpha", App.classify(sampleData, 2.0, 2.0, 3));
        assertEquals("Beta", App.classify(sampleData, 8.5, 9.5, 3));
        assertEquals("Gamma", App.classify(sampleData, -2.5, -0.5, 3));
    }

    @Test
    public void testParseCoordinates() {
        assertArrayEquals(new double[]{2.5, -3.0}, App.parseCoordinates(new String[]{"2.5", "-3.0"}), 0.001);
        assertArrayEquals(new double[]{1.0, 4.0}, App.parseCoordinates(new String[]{"1.0, 4.0"}), 0.001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseCoordinatesInvalid() {
        App.parseCoordinates(new String[]{"5.0"});
    }

    @Test
    public void testDrawChartCreatesFile() throws IOException {
        File tempFile = File.createTempFile("knn_test_", ".png");
        tempFile.deleteOnExit();

        App.drawChart(sampleData, 2.0, 2.0, "Alpha", tempFile.getAbsolutePath());

        assertTrue(tempFile.exists());
        assertTrue(tempFile.length() > 0);
    }
}
