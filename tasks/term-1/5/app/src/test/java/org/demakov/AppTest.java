package org.demakov;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    @TempDir
    Path directory;

    private List<String> run(String... args) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream console = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            App.run(args, console);
        }
        return output.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    void predictsIndependentlyOfLabelsAndCountsOnlyLabeledReviews() throws Exception {
        Path input = directory.resolve("reviews.csv");
        Files.writeString(input, """
                review,sentiment
                I love this movie.,negative
                I hate this movie.,negative
                I love this movie.<br />I hate this movie.,positive
                I hate this movie. I love this movie. I love this movie.,negative
                <br />,
                """);

        assertEquals(List.of("1: positive (разметка: negative)", "2: negative (разметка: negative)",
                "3: neutral (разметка: positive)", "4: positive (разметка: negative)", "5: neutral",
                "Обработано отзывов: 5", "positive: 2", "negative: 1", "neutral: 2",
                "Совпадения с разметкой: 1/4 (25.0%)"), run(input.toString()));
    }

    @Test
    void limitsUnlabeledInputAndWritesCsv() throws Exception {
        Path input = directory.resolve("reviews.csv");
        Path report = directory.resolve("results.csv");
        Files.writeString(input, "review\n\"Great, really great!\"\nTerrible.\n");
        List<String> lines = run(input.toString(), "--limit", "1", "--output", report.toString());
        assertTrue(lines.contains("Обработано отзывов: 1"));
        assertTrue(lines.stream().noneMatch(line -> line.contains("Совпадения")));

        try (CSVParser csv = CSVParser.parse(report, StandardCharsets.UTF_8, CSVFormat.DEFAULT)) {
            var rows = csv.getRecords();
            assertEquals(2, rows.size());
            assertEquals(List.of("id", "review", "sentiment", "predicted"), rows.getFirst().toList());
            assertEquals(List.of("1", "Great, really great!", "", "positive"), rows.getLast().toList());
        }
    }

    @Test
    void rejectsInvalidLimits() {
        assertThrows(IllegalArgumentException.class, () -> run("--limit", "0"));
        assertThrows(IllegalArgumentException.class, () -> run("--limit", "abc"));
    }

    @Test
    void protectsInputFromBeingOverwritten() throws Exception {
        Path input = directory.resolve("reviews.csv");
        Files.writeString(input, "review\nGood.\n");
        assertThrows(FileAlreadyExistsException.class,
                () -> run(input.toString(), "--output", input.toString()));
        assertEquals("review\nGood.\n", Files.readString(input));
    }
}
