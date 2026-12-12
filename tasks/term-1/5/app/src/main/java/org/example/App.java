package org.example;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.ZipInputStream;

/**
 * Usage:
 *   App                                   - demo on a few built-in reviews
 *   App <dataset.csv|.zip> [limit] [output.csv] [threads]
 *
 *   limit   - how many reviews to process (default 100, 0 = all 50 000)
 *   output  - where to write results (default results.csv)
 *   threads - parallel workers (default = half of the CPU cores)
 */
public class App {

    static final class Review {
        final int id;
        final String text;
        final String expected; // label from the dataset, may be null

        Review(int id, String text, String expected) {
            this.id = id;
            this.text = text;
            this.expected = expected;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            demo();
            return;
        }

        Path input = Paths.get(args[0]);
        int limit = args.length > 1 ? Integer.parseInt(args[1]) : 100;
        Path output = Paths.get(args.length > 2 ? args[2] : "results.csv");
        int threads = args.length > 3
                ? Integer.parseInt(args[3])
                : Math.max(1, Runtime.getRuntime().availableProcessors() / 2);

        List<Review> reviews = readReviews(input, limit);
        System.out.println("Loaded reviews: " + reviews.size() + ", threads: " + threads);
        System.out.println("Loading CoreNLP models...");
        SentimentAnalyzer analyzer = new SentimentAnalyzer();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<SentimentAnalyzer.Result>> futures = new ArrayList<>();
            for (Review review : reviews) {
                futures.add(pool.submit(() -> analyzer.analyze(review.text)));
            }

            int labelled = 0;
            int correct = 0;
            int neutral = 0;
            long start = System.currentTimeMillis();

            try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
                printer.printRecord("id", "predicted", "expected", "score", "review");

                for (int i = 0; i < reviews.size(); i++) {
                    Review review = reviews.get(i);
                    SentimentAnalyzer.Result result = futures.get(i).get();
                    String predicted = result.label.toString();

                    if (result.label == SentimentAnalyzer.Label.NEUTRAL) {
                        neutral++;
                    }
                    if (review.expected != null) {
                        labelled++;
                        if (review.expected.equalsIgnoreCase(predicted)) {
                            correct++;
                        }
                    }

                    String snippet = shorten(SentimentAnalyzer.clean(review.text), 100);
                    printer.printRecord(review.id, predicted, review.expected,
                            String.format("%.2f", result.score), snippet);
                    System.out.printf("#%d [%s] (expected: %s) %s%n",
                            review.id, predicted, review.expected, shorten(snippet, 70));
                }
            }

            double seconds = (System.currentTimeMillis() - start) / 1000.0;
            System.out.println();
            System.out.printf("Done: %d reviews in %.1f s, results saved to %s%n",
                    reviews.size(), seconds, output.toAbsolutePath());
            System.out.printf("Predicted neutral: %d%n", neutral);
            if (labelled > 0) {
                System.out.printf("Matches dataset labels: %d / %d (%.1f%%). "
                                + "Neutral predictions count as misses, the dataset has only positive/negative.%n",
                        correct, labelled, 100.0 * correct / labelled);
            }
        } finally {
            pool.shutdown();
        }
    }

    /** Reads the "review" and (optional) "sentiment" columns from a CSV or a ZIP that contains one CSV. */
    static List<Review> readReviews(Path path, int limit) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .build();

        List<Review> reviews = new ArrayList<>();
        try (InputStream in = open(path);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {

            boolean hasLabel = parser.getHeaderMap().containsKey("sentiment");
            int id = 1;
            for (CSVRecord record : parser) {
                String expected = hasLabel ? record.get("sentiment") : null;
                reviews.add(new Review(id++, record.get("review"), expected));
                if (limit > 0 && reviews.size() >= limit) {
                    break;
                }
            }
        }
        return reviews;
    }

    private static InputStream open(Path path) throws IOException {
        InputStream in = Files.newInputStream(path);
        if (path.toString().toLowerCase().endsWith(".zip")) {
            ZipInputStream zip = new ZipInputStream(in);
            if (zip.getNextEntry() == null) {
                zip.close();
                throw new IOException("Empty zip archive: " + path);
            }
            return zip; // positioned at the first (and only) file inside
        }
        return in;
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private static void demo() {
        String[] samples = {
                "This movie was absolutely wonderful. The acting was brilliant and I loved every minute.",
                "Terrible film. The plot made no sense and the acting was awful. A complete waste of time.",
                "The movie is about a man who travels to another city. It lasts two hours."
        };
        System.out.println("Loading CoreNLP models...");
        SentimentAnalyzer analyzer = new SentimentAnalyzer();
        for (String sample : samples) {
            SentimentAnalyzer.Result result = analyzer.analyze(sample);
            System.out.printf("[%s] (score %.2f) %s%n", result.label, result.score, sample);
        }
    }
}
