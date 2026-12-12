# Lab 6: KNN classifier

Group: 40102
Name: Ovi Md Shamin Yasir

## Task

- Classify 2D points with the k nearest neighbors method (KNN)
  - given: a set of points (Point + class label)
  - input: a point without a class
  - output: the class of this point
- No special libraries for classification
- Draw a plot (image) for points of at least 3 classes

## Files

- `app/points.csv` - the set of points. I wrote it by hand: 30 points, 10 for each class A, B, C.
- `app/src/main/java/org/example/App.java` - the program
- `app/src/test/java/org/example/AppTest.java` - tests

## How it works

1. Read the points from `points.csv`.
2. Take the new point (x, y) from the arguments.
3. Compute the distance from the new point to every point: `sqrt((x1-x2)^2 + (y1-y2)^2)`.
4. Sort by distance and take the k nearest (k = 3 if not given).
5. Count the classes of these k points. The class with most votes is the answer. If two classes have the same votes, the class of the closer point wins.
6. Draw the plot to `knn.png` with `BufferedImage` and `Graphics2D` (standard Java). Circles are the points from the file, the square is the new point in the color of its class.

## How to run

In the folder `tasks/term-1/6` (with Gradle 8.14.3, `gradlew` does not work because the repo has no `.jar` files):

```
gradle run --args="5 3"
gradle run --args="5 3 5"
```

The first two numbers are x and y of the new point, the third number is k (from 1 to 30). Without numbers the program takes the point (5, 3) and k = 3.

Tests:

```
gradle test
```

## Results

| New point | k | Class |
|---|---|---|
| (5, 3) | 3 | A |
| (2, 5) | 3 | A |
| (5.5, 6) | 3 | C |
| (8, 6) | 3 | B |

```
Point (5.0, 3.0), k = 3 -> class A
Plot saved to knn.png
```

![plot](app/knn.png)
