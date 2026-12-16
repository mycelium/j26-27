package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class AppTest {
    @TempDir
    Path directory;

    @Test
    void reportsEveryReviewAndPreservesOriginalFields() throws IOException {
        Path input = directory.resolve("film reviews.csv");
        Files.writeString(input, "\uFEFFsentiment,review\r\n"
                + "positive,Café was nice\r\n"
                + "positive,\"First, \"\"great\"\"\r\nsecond<br />Third<BR>Fourth<br/>Fifth\"\r\n"
                + "neutral,It exists", UTF_8);
        List<String> analyzed = new ArrayList<>();
        AtomicInteger initializations = new AtomicInteger();

        App.Result result = App.analyze(input, () -> {
            initializations.incrementAndGet();
            return text -> {
                analyzed.add(text);
                return switch (text) {
                    case "Café was nice" -> 1;
                    case "First, \"great\" second\nThird\nFourth\nFifth" -> -2;
                    default -> 0;
                };
            };
        });

        assertEquals(1, initializations.get());
        assertEquals(List.of("Café was nice", "First, \"great\" second\nThird\nFourth\nFifth", "It exists"), analyzed);
        assertEquals(3L, result.total());
        assertEquals(2L, result.matches());
        assertEquals(directory.resolve("film reviews.csv.report.csv"), result.report());

        CSVFormat format = CSVFormat.RFC4180.builder().setHeader().get();
        try (CSVParser report = CSVParser.parse(result.report(), UTF_8, format)) {
            assertEquals(List.of("review_number", "review", "sentiment", "prediction"), report.getHeaderNames());
            List<List<String>> rows = report.getRecords().stream().map(CSVRecord::toList).toList();
            assertEquals(List.of(
                    List.of("1", "Café was nice", "positive", "positive"),
                    List.of("2", "First, \"great\"\r\nsecond<br />Third<BR>Fourth<br/>Fifth", "positive", "negative"),
                    List.of("3", "It exists", "neutral", "neutral")
            ), rows);
        }
    }

    @Test
    void validatesFileAndHeaderBeforeLoadingModel() throws IOException {
        Path input = directory.resolve("reviews.csv");
        IOException missingFile = assertThrows(IOException.class,
                () -> App.analyze(input, () -> fail("Model must not load for a missing file")));
        assertTrue(missingFile.getMessage().contains("недоступен"));

        Files.writeString(input, "review,label\nA film,positive\n", UTF_8);
        IOException missingColumn = assertThrows(IOException.class,
                () -> App.analyze(input, () -> fail("Model must not load for an invalid header")));
        assertTrue(missingColumn.getMessage().contains("review и sentiment"));
    }

    @ParameterizedTest
    @CsvSource(value = {"Missing label|ожидалось 2 полей CSV", "\"Unclosed quote|Не удалось прочитать"}, delimiter = '|')
    void reportsMalformedRecordWithoutPublishingPartialReport(String malformed, String reason) throws IOException {
        Path input = directory.resolve("reviews.csv");
        Files.writeString(input, "review,sentiment\nA film,neutral\n" + malformed, UTF_8);

        IOException error = assertThrows(IOException.class, () -> App.analyze(input, () -> text -> 0));

        assertTrue(error.getMessage().contains("№2"));
        assertTrue(error.getMessage().contains(reason));
        assertFalse(Files.exists(directory.resolve("reviews.csv.report.csv")));
    }
}
