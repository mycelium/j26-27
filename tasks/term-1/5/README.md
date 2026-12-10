# Lab 5: Sentiment analysis with CoreNLP

Group: 40102
Name: Ovi Md Shamin Yasir

## Task

Take movie reviews and give every review a rating: positive, negative or neutral. I use the Java library Stanford CoreNLP and the dataset IMDB Dataset (50000 reviews, a csv file with the columns `review` and `sentiment`).

## Files

All the code is in `app/src/main/java/org/example/`:

- `App.java` - the main program. It reads the reviews, chooses which of them to rate, rates them (several at the same time), prints the progress and saves the result to a file.
- `ReviewReader.java` - reads the csv file. A review with commas or quotes is written inside `"..."`, so I read the label after the last comma and remove the outer quotes. The html tag `<br />` is changed to a space.
- `Review.java` - one review: the text, the label from the dataset and its number in the dataset.
- `SentimentAnalyzer.java` - the only class that uses CoreNLP. It gives one number for every sentence.
- `Rating.java` - makes the rating of the whole review from the numbers of its sentences.
- `app/src/test/.../AppTest.java` - tests for the parts that do not need CoreNLP.

I also changed `app/build.gradle.kts`: I added CoreNLP (the library and the models) and gave the program 6 GB of memory. The other files of the project (`settings.gradle.kts`, `gradle.properties`, `gradlew` and so on) are the same as in the skeleton.

## How it works

1. The program reads all the reviews from the file (the whole file has 50000). It rates the **first 200 reviews** and **300 more reviews chosen by chance** from all the other reviews, so 500 reviews. The random choice uses a fixed number (seed 42), so the program gives the same 300 reviews every time and the result can be repeated. The 300 random reviews are there because the first 200 are only the beginning of the file. All this can be changed with the arguments (see "How to run"), for example `all` rates all the 50000 reviews.
2. CoreNLP does these steps: `tokenize` (words), `ssplit` (sentences), `pos` (part of speech), `parse` (the parse tree of the sentence) and `sentiment`. The sentiment step needs the parse tree, so it is the slow one.
3. CoreNLP rates every **sentence** with one of 5 levels. I change them to numbers: Very negative = -2, Negative = -1, Neutral = 0, Positive = +1, Very positive = +2.
4. A review has many sentences, so I take the **average** of the numbers. If the average is above 0.2 the review is `positive`, if it is below -0.2 it is `negative`, in the other cases it is `neutral`. The value 0.2 is in `Rating.NEUTRAL_ZONE`.
5. Sentences with more than 80 words are skipped, because the parser is very slow on them.
6. One review needs about one second, so the program rates several reviews at the same time with a pool of threads (6 threads by default). All the reviews are given to the threads, and the main thread takes the results one by one in the same order. After every 100 reviews it saves the results to the file and prints how many reviews are done and how much time is left.
7. At the end the program prints how many reviews are positive, negative and neutral, and how often the rating is the same as the label in the dataset. The dataset has no neutral label, so the first number does not count the neutral reviews, and the second number counts them as wrong.

The results are saved to `results.csv`. The columns are: the number of the review in this file, its number in the dataset (`dataset_number`), the rating, the label of the dataset, the average, the numbers of all the sentences (`scores`) and the start of the review. The sentence numbers are saved, so another rule for the rating (another neutral zone, for example) can be tried on the file without running CoreNLP again.

## How to run

The project uses Java 23, like the skeleton of the lab (Gradle downloads it by itself if it is not installed). I used Gradle 8.14.3. The `gradlew` file of the repo does not work, because the repo does not keep `.jar` files.

Put the dataset file outside of the repo and give it a name without spaces, for example `D:\myMess\6_java\imdb.csv`. Then in the folder `tasks\term-1\5`:

```
gradle run --args="D:/myMess/6_java/imdb.csv"
```

This rates the first 200 reviews and 300 random reviews (500 reviews, about 5 minutes). To try only the first 20 reviews:

```
gradle run --args="D:/myMess/6_java/imdb.csv 20 0"
```

To rate all the 50000 reviews (it needs many hours):

```
gradle run --args="D:/myMess/6_java/imdb.csv all 0 results-all.csv"
```

The arguments are:

1. the path to the csv file (with `/`, not `\`),
2. how many reviews to take from the beginning of the file: a number or `all` (200 by default),
3. how many more reviews to choose by chance from the other reviews (300 by default),
4. the name of the output file (`results.csv` by default, it is created in the folder `app`),
5. the number of threads (6 by default, or less if the computer has fewer processors).

The first run downloads CoreNLP and its models (about 500 MB), so it takes a long time. After the start the program prints nothing for some time, because CoreNLP loads the models.

The tests:

```
gradle test
```

## Results

I ran the program with the default arguments: the first 200 reviews and 300 random reviews (500 reviews, 6 threads). This is the end of the output:

```
Summary for 500 reviews
positive: 107
negative: 225
neutral: 168
Same as the dataset label (neutral not counted): 282 of 332 (84.9%)
Same as the dataset label (neutral counted as wrong): 282 of 500 (56.4%)
Time: 5 min 23 s, 0.65 s for one review
```

The labels in the dataset for these 500 reviews are 243 positive and 257 negative. I also looked at the file `results.csv`:

- The first 200 reviews: 117 of 135 are the same as the label (86.7%). The 300 random reviews: 165 of 197 (83.8%). So the random reviews give almost the same result as the beginning of the file.
- CoreNLP leans to negative. From the 50 ratings that are different from the label, 45 are positive reviews that were rated negative, and only 5 are negative reviews that were rated positive.
- 168 reviews are neutral (96 of them are positive in the dataset and 72 are negative). The IMDB reviews are long and have both good and bad sentences, so the average is often near 0.
- 3 reviews have no sentence numbers. Each of them is one very long sentence (more than 80 words), which the program skips, so they are rated neutral.

I did not rate all 50000 reviews, because it needs many hours (about 8 to 9 hours with 6 threads). The program can do it, the command is in the part "How to run".

## Notes

- CoreNLP was trained on short sentences from Rotten Tomatoes movie reviews. The IMDB reviews are long and have many sentences, so the rating is not perfect.
- The parser is slow: one review needs about 1.3 to 1.6 seconds with one thread on my computer. All 50000 reviews would need about 18 to 22 hours with one thread. That is why the program uses several threads. The number of reviews and the number of threads are arguments, so it is easy to try a small part first. That is why I rated 500 reviews and not all the 50000.
- If the program stops with the error `OutOfMemoryError`, run it with fewer threads (the last argument).
