package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentimentAnalysisTest {
    @Test void writesOnlyRequestedReviews(@TempDir Path dir) throws IOException {
        Path input = dir.resolve("reviews.csv");
        String first = "\"I loved it, it was fantastic!\",positive";
        Files.write(input, List.of("review,sentiment", first, "Bad film.,negative"));

        SentimentAnalysis.main(new String[]{input.toString(), "1"});

        assertEquals(List.of("review,sentiment,prediction", first + ",positive"),
                Files.readAllLines(dir.resolve("reviews.csv.results.csv")));
    }
}
