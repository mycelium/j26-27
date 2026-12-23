package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void rejectsOutputPathThatResolvesToInputFile() throws Exception {
        Path input = temporaryDirectory.resolve("reviews.csv");
        Files.writeString(input, "review,sentiment\n");

        assertThrows(
                IllegalArgumentException.class,
                () -> App.validateDistinctPaths(input, temporaryDirectory.resolve("./reviews.csv"))
        );
    }

    @Test
    void preservesExistingOutputWhenInputHeaderIsInvalid() throws Exception {
        Path input = temporaryDirectory.resolve("reviews.csv");
        Path output = temporaryDirectory.resolve("report.csv");
        Files.writeString(input, "text,label\nA review,positive\n");
        Files.writeString(output, "previous report\n");

        assertThrows(
                java.io.IOException.class,
                () -> App.processFile(input, output, 1, null)
        );

        assertEquals("previous report\n", Files.readString(output));
    }
}
