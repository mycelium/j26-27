package org.example;

// One review from the file: the text, the label that is written in the dataset
// and the place of the review in the dataset.
public class Review {

    public final String text;
    public final String label;  // "positive" or "negative", from the dataset
    public final int number;    // 1 = the first review of the dataset, 2 = the second, ...

    public Review(String text, String label, int number) {
        this.text = text;
        this.label = label;
        this.number = number;
    }
}
