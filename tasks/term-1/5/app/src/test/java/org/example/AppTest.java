package org.example;

import org.apache.commons.csv.CSVFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
    @TempDir
    Path directory;

    @Test
    void predictsFromTextAndPreservesOriginalFields() throws IOException {
        Path input = directory.resolve("input.csv");
        Path output = directory.resolve("output.csv");
        Files.writeString(input, """
                review,sentiment
                "I loved this movie!<br />The acting was excellent.",negative
                "An awful, boring film.
                I hated it.",positive
                "The film is ""90 minutes"" long.",neutral
                I loved it!,positive
                """);

        assertEquals(3, App.analyzeReviews(input, output, 3));
        try (var reader = Files.newBufferedReader(output);
             var report = CSVFormat.DEFAULT.builder().setHeader().get().parse(reader)) {
            var records = report.getRecords();
            assertEquals(3, records.size());
            assertEquals("negative", records.getFirst().get("sentiment"));
            assertEquals("positive", records.getFirst().get("prediction"));
            assertEquals("An awful, boring film.\nI hated it.", records.get(1).get("review"));
            assertEquals("negative", records.get(1).get("prediction"));
            assertEquals("The film is \"90 minutes\" long.", records.getLast().get("review"));
            assertEquals("neutral", records.getLast().get("prediction"));
        }
    }

    @Test
    void acceptsUnlabeledReviewsAndEmptyText() throws IOException {
        Path input = directory.resolve("input.csv");
        Path output = directory.resolve("output.csv");
        Files.writeString(input, "review\n<br />\nI loved this movie!\n");

        assertEquals(2, App.analyzeReviews(input, output, 0));
        try (var reader = Files.newBufferedReader(output);
             var report = CSVFormat.DEFAULT.builder().setHeader().get().parse(reader)) {
            var records = report.getRecords();
            assertEquals("", records.getFirst().get("sentiment"));
            assertEquals("neutral", records.getFirst().get("prediction"));
            assertEquals("positive", records.getLast().get("prediction"));
        }
    }

    @Test
    void rejectsMissingReviewColumn() throws IOException {
        Path input = directory.resolve("input.csv");
        Files.writeString(input, "sentiment\npositive\n");

        assertThrows(IllegalArgumentException.class,
                () -> App.analyzeReviews(input, directory.resolve("output.csv"), 0));
    }
}
