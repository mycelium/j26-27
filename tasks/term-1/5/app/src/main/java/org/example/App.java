package org.example;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class App {

    // The results are saved to the file after every 100 reviews, so they
    // are not lost if the program stops.
    private static final int SAVE_EVERY = 100;

    // If there are more reviews than this, the program does not print every
    // review, only the progress after every save (the file has all of them).
    private static final int PRINT_ALL_LIMIT = 200;

    // The random reviews are chosen with this number, so with the same number
    // we get the same reviews every time and the result can be repeated.
    private static final long SEED = 42;

    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 1) {
            System.out.println("Usage: gradle run --args=\"<reviews.csv> [first reviews or all] [random reviews] [output file] [threads]\"");
            System.out.println("Example: gradle run --args=\"D:/data/imdb.csv 200 300 results.csv 6\"");
            return;
        }

        Path file = Paths.get(args[0]);

        // by default: the first 200 reviews of the file ...
        int first = 200;
        if (args.length >= 2) {
            if (args[1].equals("all")) {
                first = Integer.MAX_VALUE; // all the reviews, so there is nothing left to choose by chance
            } else {
                first = Integer.parseInt(args[1]);
            }
        }

        // ... and 300 more reviews, chosen by chance from all the other reviews
        int random = 300;
        if (args.length >= 3) {
            random = Integer.parseInt(args[2]);
        }

        String outputName = "results.csv";
        if (args.length >= 4) {
            outputName = args[3];
        }

        // how many reviews are rated at the same time
        int threads = Math.min(6, Runtime.getRuntime().availableProcessors());
        if (args.length >= 5) {
            threads = Integer.parseInt(args[4]);
        }

        List<Review> all = ReviewReader.read(file);
        List<Review> reviews = choose(all, first, random);
        System.out.println("Read " + all.size() + " reviews from " + file);
        int firstCount = Math.min(first, all.size());
        System.out.println("Chosen " + reviews.size() + " reviews: the first " + firstCount
                + " and " + (reviews.size() - firstCount) + " random (seed " + SEED + ")");
        System.out.println("Loading CoreNLP, it can take some time...");
        SentimentAnalyzer analyzer = new SentimentAnalyzer();
        System.out.println("Rating with " + threads + " threads");

        int positive = 0;
        int negative = 0;
        int neutral = 0;
        int errors = 0;  // reviews where CoreNLP failed (they are counted as neutral)
        int checked = 0; // reviews with the rating positive or negative
        int same = 0;    // from them: the rating is the same as the label in the dataset

        long startTime = System.currentTimeMillis();
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        try (BufferedWriter out = Files.newBufferedWriter(Paths.get(outputName), StandardCharsets.UTF_8)) {
            // "scores" are the numbers of all the sentences of the review (see Rating).
            // They are saved, so another rule for the rating can be tried
            // later on the file, without running CoreNLP again.
            out.write("number,dataset_number,rating,dataset_label,average,scores,review_start\n");

            // Give all the reviews to the threads. They work in the background,
            // and the main thread takes the results below.
            List<Future<List<Integer>>> results = new ArrayList<>();
            for (Review review : reviews) {
                final String text = review.text;
                results.add(pool.submit(() -> analyzer.sentenceScores(text)));
            }
            pool.shutdown(); // no new work, the threads stop when all the reviews are done

            // Take the results one by one, in the same order as the reviews.
            for (int i = 0; i < reviews.size(); i++) {
                Review review = reviews.get(i);

                List<Integer> scores;
                try {
                    scores = results.get(i).get();
                } catch (ExecutionException e) {
                    System.out.println("Error in review " + (i + 1) + ": " + e.getCause());
                    scores = new ArrayList<>();
                    errors++;
                }
                String rating = Rating.labelOf(scores);

                if (rating.equals("positive")) {
                    positive++;
                } else if (rating.equals("negative")) {
                    negative++;
                } else {
                    neutral++;
                }

                // The dataset has only positive and negative labels,
                // so a neutral rating is not compared.
                if (!rating.equals("neutral")) {
                    checked++;
                    if (rating.equals(review.label)) {
                        same++;
                    }
                }

                String start = shortText(review.text);
                if (reviews.size() <= PRINT_ALL_LIMIT) {
                    System.out.println((i + 1) + ". " + rating + " (dataset: " + review.label + ") " + start);
                }

                String average = String.format(Locale.US, "%.3f", Rating.average(scores));
                out.write((i + 1) + "," + review.number + "," + rating + "," + review.label + ","
                        + average + "," + joinScores(scores) + "," + quote(start) + "\n");

                if ((i + 1) % SAVE_EVERY == 0 || i == reviews.size() - 1) {
                    out.flush();
                    if (reviews.size() > PRINT_ALL_LIMIT) {
                        printProgress(i + 1, reviews.size(), startTime);
                    }
                }
            }
        } finally {
            pool.shutdownNow(); // if something went wrong, stop the threads
        }

        double seconds = (System.currentTimeMillis() - startTime) / 1000.0;

        System.out.println();
        System.out.println("Summary for " + reviews.size() + " reviews");
        System.out.println("positive: " + positive);
        System.out.println("negative: " + negative);
        System.out.println("neutral: " + neutral);
        if (errors > 0) {
            System.out.println("errors: " + errors);
        }
        if (checked > 0) {
            double percent = 100.0 * same / checked;
            System.out.println("Same as the dataset label (neutral not counted): "
                    + same + " of " + checked + " (" + String.format("%.1f", percent) + "%)");
            double percentAll = 100.0 * same / reviews.size();
            System.out.println("Same as the dataset label (neutral counted as wrong): "
                    + same + " of " + reviews.size() + " (" + String.format("%.1f", percentAll) + "%)");
        }
        if (!reviews.isEmpty()) {
            System.out.println("Time: " + formatTime(seconds) + ", "
                    + String.format("%.2f", seconds / reviews.size()) + " s for one review");
        }
        System.out.println("The results are saved in " + outputName);
    }

    // The first "first" reviews of the dataset, and then "randomCount" reviews
    // chosen by chance from all the other reviews (so no review is taken twice).
    static List<Review> choose(List<Review> all, int first, int randomCount) {
        int firstCount = Math.min(first, all.size());
        List<Review> chosen = new ArrayList<>(all.subList(0, firstCount));

        List<Review> rest = new ArrayList<>(all.subList(firstCount, all.size()));
        Collections.shuffle(rest, new Random(SEED));
        int take = Math.min(randomCount, rest.size());
        chosen.addAll(rest.subList(0, take));

        return chosen;
    }

    // One line about the progress: how many reviews are done and how much time is left.
    private static void printProgress(int done, int total, long startTime) {
        double seconds = (System.currentTimeMillis() - startTime) / 1000.0;
        double left = seconds / done * (total - done);
        System.out.println(done + " of " + total + " reviews done, time: " + formatTime(seconds)
                + ", about " + formatTime(left) + " left");
    }

    // 4000.0 seconds -> "1 h 6 min"
    private static String formatTime(double seconds) {
        long total = Math.round(seconds);
        long hours = total / 3600;
        long minutes = (total % 3600) / 60;
        long secs = total % 60;
        if (hours > 0) {
            return hours + " h " + minutes + " min";
        }
        if (minutes > 0) {
            return minutes + " min " + secs + " s";
        }
        return secs + " s";
    }

    // [1, -1, 0] -> "1 -1 0"
    private static String joinScores(List<Integer> scores) {
        StringBuilder text = new StringBuilder();
        for (int score : scores) {
            if (text.length() > 0) {
                text.append(" ");
            }
            text.append(score);
        }
        return text.toString();
    }

    // The first 70 characters of the review, to show it in one line.
    private static String shortText(String text) {
        if (text.length() <= 70) {
            return text;
        }
        return text.substring(0, 70) + "...";
    }

    // Puts the text in "..." for the csv file (a quote inside is written twice).
    private static String quote(String text) {
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
