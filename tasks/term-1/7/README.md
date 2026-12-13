# Lab 7: Parallel matrix multiplication

Group: 40102
Name: Ovi Md Shamin Yasir

## Task

- Make the function `public static double[][] multiplyParallel(double[][] firstMatrix, double[][] secondMatrix)` that uses several threads
- Print the time for big matrices
- Compare the time with the single-thread version from lab 1
- Find the best number of threads for my computer and describe how I chose it

## Files

`MatrixMultPar.java` has:

- `multiplyParallel(first, second)` - the function from the task. It uses as many threads as the computer has (`Runtime.getRuntime().availableProcessors()`).
- `multiplyParallel(first, second, threads)` - the same with a given number of threads. I use it to find the best number.
- `multiply` - the single-thread version from lab 1 (loops `i, k, j`), to compare the time.
- `main` - a small test, the time for big matrices, and the test of different numbers of threads.

The class in the given file was called `MatrixMult`, but the file is `MatrixMultPar.java`, so I renamed the class to `MatrixMultPar` (in Java a public class must have the same name as its file).

## How it works

Every row of the result is computed only from one row of the first matrix and the whole second matrix. So the rows do not depend on each other and can be computed at the same time.

1. The rows of the result are split into equal parts, one part for every thread. For example, with 4 threads and 1000 rows: rows 0-249, 250-499, 500-749, 750-999.
2. Every thread is a `new Thread(() -> ...)` that computes its rows with the same fast loops `i, k, j` as in lab 1.
3. `join()` waits until all the threads are finished, then the result is returned.

The threads write to different rows of `result`, so they never write to the same place and no locks are needed.

## How to run

```
javac MatrixMultPar.java
java MatrixMultPar
```

## Results

My computer: ASUS Vivobook M7600QE, AMD Ryzen 7 5800H (8 cores, 16 threads, so `availableProcessors()` = 16), 16 GB RAM (Windows shows 15 GB), Windows, Java 17 (Temurin 17.0.20.1).

```
size       1 thread (lab 1)   16 threads   speed-up   same result
500x500            15 ms            5 ms      3.00x   true
1000x1000         149 ms           28 ms      5.32x   true
1500x1500         917 ms          149 ms      6.15x   true
2000x2000        2438 ms          357 ms      6.83x   true
```

- The parallel version gives the same result as the single-thread one (`same result` = true, every number is compared).
- For bigger matrices the speed-up is bigger. For 500x500 the work is small, so starting the threads takes a big part of the time. For 2000x2000 the parallel version is almost 7 times faster.

## How I chose the number of threads

I took one big size (1500x1500) and measured the time with 1, 2, 3, ... up to 32 threads (2 times the number of processors). Every time is the best of 3 runs, and before measuring the program runs the multiplication once, so the JIT compiler has already compiled the code.

| Threads | Time | | Threads | Time |
|---|---|---|---|---|
| 1 | 708 ms | | 13 | **126 ms** |
| 2 | 436 ms | | 14 | 126 ms |
| 4 | 338 ms | | 15 | 129 ms |
| 6 | 239 ms | | 16 | 142 ms |
| 8 | 188 ms | | 20 | 140 ms |
| 10 | 158 ms | | 24 | 167 ms |
| 12 | 127 ms | | 32 | 166 ms |

- Up to 8 threads the time goes down fast (708 -> 188 ms), from 8 to 12 threads it goes down slower (188 -> 127 ms).
- From 12 to 15 threads the time is almost the same (126-129 ms). The best was 13 threads: 126 ms, 5.6 times faster than 1 thread.
- With 16 and more threads it does not get faster, it gets a bit slower. There are no more free processors, so the threads only wait and switch, and other programs on the computer also use some processors. All threads also read the same second matrix from memory, so memory speed is a limit too.
- My processor has 8 real cores, and every core can run 2 threads (that is why Java sees 16). Two threads on one core share the same core, so they are not 2 times faster than one. That is why the time goes down fast up to 8 threads (one thread for every core) and slower after that, and why the speed-up is about 6-7 times and not 16.
- The times jump a little between runs (for example 1 thread was 708 ms here and 917 ms in the first table). Also not all the work is parallel: making the matrices and starting the threads is done by one thread.

I ran the program a second time to check. The best was again 13 threads (113 ms, 1 thread was 795 ms), and with more than 13 threads the time stayed between 117 and 156 ms, so it did not get faster. The exact times are a bit different every run, but the result is the same.

So for my computer the best number is about **12-14 threads**. `multiplyParallel` uses `availableProcessors()` (16 here), which is close to the best (142 ms against 126 ms) and also works on other computers without changes.
