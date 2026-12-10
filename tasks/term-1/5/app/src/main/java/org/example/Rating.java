package org.example;

import java.util.List;

// Here we turn the CoreNLP answers for the sentences into one rating for the whole review.
//
// CoreNLP gives every sentence one of 5 levels. I change them to numbers:
//   Very negative = -2, Negative = -1, Neutral = 0, Positive = +1, Very positive = +2
// The review rating is made from the average of its sentences.
public class Rating {

    // If the average is between -NEUTRAL_ZONE and +NEUTRAL_ZONE, the review is neutral.
    // I chose 0.2 as a first guess, it can be changed.
    public static final double NEUTRAL_ZONE = 0.2;

    // Name of the level from CoreNLP -> number from -2 to +2
    public static int scoreOf(String sentimentName) {
        if (sentimentName == null) {
            return 0;
        }

        switch (sentimentName) {
            case "Very negative":
                return -2;
            case "Negative":
                return -1;
            case "Positive":
                return 1;
            case "Very positive":
                return 2;
            default:
                return 0; // "Neutral" and anything we do not know
        }
    }

    // The average of the sentence numbers (0 if there are no sentences).
    public static double average(List<Integer> scores) {
        if (scores.isEmpty()) {
            return 0;
        }

        int sum = 0;
        for (int score : scores) {
            sum = sum + score;
        }
        return (double) sum / scores.size();
    }

    // The final rating of the review: "positive", "negative" or "neutral".
    public static String labelOf(List<Integer> scores) {
        double average = average(scores);

        if (average > NEUTRAL_ZONE) {
            return "positive";
        }
        if (average < -NEUTRAL_ZONE) {
            return "negative";
        }
        return "neutral";
    }
}
