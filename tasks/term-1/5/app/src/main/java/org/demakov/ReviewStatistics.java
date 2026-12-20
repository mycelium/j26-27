package org.demakov;

import java.io.PrintStream;
import java.util.EnumMap;
import java.util.Locale;

import org.demakov.model.Review;
import org.demakov.model.Sentiment;

class ReviewStatistics {
    private final EnumMap<Sentiment, Integer> counts = new EnumMap<>(Sentiment.class);
    private int total;
    private int labeled;
    private int matches;

    void add(Review review) {
        total++;
        Sentiment prediction = review.getPredictedSentiment();
        counts.merge(prediction, 1, Integer::sum);
        if (review.getInitialSentiment() != null) {
            labeled++;
            if (prediction == review.getInitialSentiment()) {
                matches++;
            }
        }
    }

    int total() {
        return total;
    }

    void print(PrintStream out) {
        out.println("Обработано отзывов: " + total);
        for (Sentiment sentiment : Sentiment.values()) {
            out.printf("%s: %d%n", sentiment.label(), counts.getOrDefault(sentiment, 0));
        }
        if (labeled > 0) {
            out.printf(Locale.ROOT, "Совпадения с разметкой: %d/%d (%.1f%%)%n",
                    matches, labeled, 100.0 * matches / labeled);
        }
    }
}
