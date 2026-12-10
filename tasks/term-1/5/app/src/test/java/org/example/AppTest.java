package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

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
}
