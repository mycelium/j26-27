package org.demakov.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.demakov.model.Review;
import org.demakov.model.Sentiment;

public class ReviewReader implements Iterator<Review>, AutoCloseable {
    private final CSVParser parser;
    private final Iterator<CSVRecord> iterator;

    public ReviewReader(Path filepath) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        parser = CSVParser.parse(filepath, StandardCharsets.UTF_8, format);
        if (!parser.getHeaderNames().contains("review")) {
            parser.close();
            throw new IOException("В CSV отсутствует столбец review.");
        }
        iterator = parser.iterator();
    }

    @Override
    public boolean hasNext() {
        return iterator.hasNext();
    }

    @Override
    public Review next() {
        CSVRecord record = iterator.next();
        String text = record.get("review");
        if (!record.isSet("sentiment") || record.get("sentiment").isBlank()) {
            return new Review(text, null);
        }
        String label = record.get("sentiment").trim().toUpperCase(Locale.ROOT);
        return new Review(text, Sentiment.valueOf(label));
    }

    @Override
    public void close() throws IOException {
        parser.close();
    }
}
