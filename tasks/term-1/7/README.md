# Lab 7: Parallel matrix multiplication

`MatrixMultPar` multiplies matrices by rows. Each worker writes to its own result rows, so the workers do not share mutable cells. The sequential baseline uses the same i-k-j loop order as lab 1.

Run `javac MatrixMultPar.java MatrixMultParTest.java && java MatrixMultParTest` for correctness checks. Run `java MatrixMultPar` for the benchmark; it warms up the methods, compares the sequential version with 1, 2, 4, and up to 16 available processors, and reports the fastest tested thread count. The defaults use 700 x 700 matrices and four timing runs; pass matrix size and repetitions as arguments to change them.
