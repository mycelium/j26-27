# Lab 5: Sentiment analysis with CoreNLP

Group: 40102
Name: Ovi Md Shamin Yasir

## Task

Take movie reviews and give every review a rating: positive, negative or neutral. Use the Java library Stanford CoreNLP and the IMDB dataset (50000 reviews, a csv file with the columns `review` and `sentiment`).

## Files

- `app/src/main/java/org/example/App.java` - the program
- `app/src/test/java/org/example/AppTest.java` - tests
- `app/build.gradle.kts` - I added Stanford CoreNLP (library and models) and Apache Commons CSV

## How it works

1. The csv file is read with Apache Commons CSV (the reviews have commas and quotes inside, the library handles them). `<br />` in the text is changed to a space.
2. CoreNLP splits the review into sentences and gives every sentence a sentiment. I change it to a number:
   Very negative = 0, Negative = 1, Neutral = 2, Positive = 3, Very positive = 4.
3. The rating of the review is the average of its sentences:
   - average > 2.2 -> `positive`
   - average < 1.8 -> `negative`
   - otherwise -> `neutral`
4. Sentences with more than 80 words are skipped, the parser is very slow on them.
5. The program prints every review with its rating and the label from the dataset, and at the end how many are positive, negative and neutral and how many are the same as the dataset.

## How to run

In the folder `tasks/term-1/5` (with Gradle 8.14.3, `gradlew` does not work because the repo has no `.jar` files):

```
gradle run --args="D:/myMess/6_java/imdb.csv"
gradle run --args="D:/myMess/6_java/imdb.csv 200"
```

The first argument is the csv file (with `/`), the second is how many reviews to rate from the start of the file. Without the second argument all the reviews are rated. The first run downloads CoreNLP and the models (about 500 MB).

Tests:

```
gradle test
```

## Results

I ran it on the first 200 reviews:

```
gradle run --args="D:/myMess/6_java/imdb.csv 200"
```

The end of the output:

```
Reviews: 200
positive: 38, negative: 97, neutral: 65
Same as dataset: 117 of 200
Same as dataset (without neutral): 117 of 135
Time: 429 s
```

| Rating \ Dataset | positive | negative |
|---|---|---|
| positive | 36 | 2 |
| negative | 16 | 81 |
| neutral | 33 | 32 |

- Without neutral reviews, 117 of 135 ratings are the same as the dataset (86.7%). With neutral counted as wrong it is 117 of 200 (58.5%), because the dataset has only positive and negative labels.
- CoreNLP leans to negative: 16 positive reviews got `negative`, but only 2 negative reviews got `positive`.
- 65 reviews are neutral. IMDB reviews are long and have good and bad sentences, so the average is often near 2.
- One review takes about 2 seconds, so all 50000 reviews would take more than a day. That is why I tested 200 reviews with the second argument.
