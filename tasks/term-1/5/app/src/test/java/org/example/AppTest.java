package org.example;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// These tests check the parts that do not need CoreNLP.
class AppTest {

    @Test
    void namesOfLevelsAreChangedToNumbers() {
        assertEquals(-2, Rating.scoreOf("Very negative"));
        assertEquals(-1, Rating.scoreOf("Negative"));
        assertEquals(0, Rating.scoreOf("Neutral"));
        assertEquals(1, Rating.scoreOf("Positive"));
        assertEquals(2, Rating.scoreOf("Very positive"));
        assertEquals(0, Rating.scoreOf(null));
    }

    @Test
    void ratingOfReview() {
        assertEquals("positive", Rating.labelOf(Arrays.asList(1, 2, 0)));
        assertEquals("negative", Rating.labelOf(Arrays.asList(-1, -2, 0)));
        assertEquals("neutral", Rating.labelOf(Arrays.asList(1, -1)));
        assertEquals("neutral", Rating.labelOf(Collections.emptyList()));
    }

    @Test
    void lineWithQuotesAndCommas() {
        Review review = ReviewReader.parseLine("\"He said \"\"good, very good\"\".<br />Yes\",positive", 7);
        assertEquals("He said \"good, very good\". Yes", review.text);
        assertEquals("positive", review.label);
        assertEquals(7, review.number);
    }

    @Test
    void lineWithoutQuotes() {
        Review review = ReviewReader.parseLine("A bad film,negative", 1);
        assertEquals("A bad film", review.text);
        assertEquals("negative", review.label);
    }

    // 10 reviews with the numbers 1..10
    private List<Review> tenReviews() {
        List<Review> reviews = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            reviews.add(new Review("text " + i, "positive", i));
        }
        return reviews;
    }

    @Test
    void firstReviewsAndRandomReviews() {
        List<Review> chosen = App.choose(tenReviews(), 2, 3);

        assertEquals(5, chosen.size());
        // the first two are the first two of the dataset
        assertEquals(1, chosen.get(0).number);
        assertEquals(2, chosen.get(1).number);

        // the random ones are from the other reviews, and no review is taken twice
        Set<Integer> numbers = new HashSet<>();
        for (Review review : chosen) {
            numbers.add(review.number);
        }
        assertEquals(5, numbers.size());
    }

    @Test
    void randomReviewsAreTheSameEveryTime() {
        List<Review> a = App.choose(tenReviews(), 2, 3);
        List<Review> b = App.choose(tenReviews(), 2, 3);

        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).number, b.get(i).number);
        }
    }

    @Test
    void askingForMoreReviewsThanThereAre() {
        assertEquals(10, App.choose(tenReviews(), 8, 5).size());
        assertEquals(10, App.choose(tenReviews(), Integer.MAX_VALUE, 300).size());
        assertEquals(3, App.choose(tenReviews(), 3, 0).size());
    }
}
