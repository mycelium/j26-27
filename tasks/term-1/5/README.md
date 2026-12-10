# Lab 5: Sentiment analysis

The app uses Stanford CoreNLP's pretrained sentiment model to classify reviews as negative, neutral, or positive. It reads the CSV row by row and writes each review, its dataset label, the prediction, and whether they match.

Put `IMDB Dataset.csv` in this directory and run:

```sh
gradle :app:run --args="--input 'IMDB Dataset.csv' --limit 100"
```

Omit `--limit` to process the full dataset. Results go to `artifacts/sentiment_predictions.csv`. CoreNLP predicts five sentiment levels; the app averages the scores across sentences and maps them to three classes. The IMDB dataset itself has only positive and negative labels.
