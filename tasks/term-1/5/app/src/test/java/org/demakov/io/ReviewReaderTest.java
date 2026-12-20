package org.demakov.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.NoSuchElementException;

import org.demakov.model.Review;
import org.demakov.model.Sentiment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ReviewReaderTest {
    @TempDir
    Path directory;

    @Test
    void readsQuotedMultilineReviewsInOrder() throws IOException {
        Path file = directory.resolve("reviews.csv");
        Files.writeString(file, """
                review,sentiment
                "Great, ""really""
                great!",positive
                Terrible.,negative
                """);

        try (ReviewReader reader = new ReviewReader(file)) {
            assertTrue(reader.hasNext());
            Review first = reader.next();
            assertEquals("Great, \"really\"\ngreat!", first.getText());
            assertEquals(Sentiment.POSITIVE, first.getInitialSentiment());
            assertNull(first.getPredictedSentiment());

            Review second = reader.next();
            assertEquals("Terrible.", second.getText());
            assertEquals(Sentiment.NEGATIVE, second.getInitialSentiment());
            assertFalse(reader.hasNext());
            assertThrows(NoSuchElementException.class, reader::next);
        }
    }

    @Test
    void skipsHeaderWhenThereAreNoReviews() throws IOException {
        Path file = directory.resolve("empty.csv");
        Files.writeString(file, "review,sentiment\n");
        try (ReviewReader reader = new ReviewReader(file)) {
            assertFalse(reader.hasNext());
        }
    }

    @Test
    void reportsMissingFile() {
        assertThrows(NoSuchFileException.class, () -> new ReviewReader(directory.resolve("missing.csv")));
    }
}
