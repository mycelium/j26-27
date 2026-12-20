package org.demakov.model;

public class Review {
    private final String text;
    private final Sentiment initialSentiment;
    private Sentiment predictedSentiment;
    
    
    public Review(String text, Sentiment initialSentiment) {
        this.text = text;
        this.initialSentiment = initialSentiment;
    }
    
    public String getText() {
        return text;
    }
    
    public Sentiment getInitialSentiment() {
        return initialSentiment;
    }
    
    public Sentiment getPredictedSentiment() {
        return predictedSentiment;
    }

    public void setPredictedSentiment(Sentiment predictedSentiment) {
        this.predictedSentiment = predictedSentiment;
    }
}