file:///C:/Users/arllr/j26-27/tasks/term-1/2/Main.scala
empty definition using pc, found symbol in pc: 
semanticdb not found
empty definition using fallback
non-local guesses:
	 -common/Array.
	 -Array.
	 -scala/Predef.Array.
offset: 2268
uri: file:///C:/Users/arllr/j26-27/tasks/term-1/2/Main.scala
text:
```scala
package recfun
import common._
import scala.collection.mutable.Stack
import scala.io.StdIn.readLine

object Main {
  def main(args: Array[String]) = {
    println("Pascal's Triangle")
    for (row <- 0 to 10) {
      for (col <- 0 to row)
        print(pascal(col, row) + " ")
      println()
    }

    println("\nParentheses Balancing")
    println(balance(List('(', '(', ')', ')')))
    println(balance(List('(', ')', ')')))

    println("\nCounting Change")
    println(countChange(5, List(2, 3)))

    println("\nN-Queens")
    println(nQueens(4).map(_.mkString("[", ", ", "]")))

  }

  /**
   * Exercise 1
   */
  def pascal(c: Int, r: Int): Int = {
    if (c == 0 || c == r) 1
    else pascal (c - 1, r - 1) + pascal (c, r - 1)
  }

  /**
   * Exercise 2 Parentheses Balancing
   */
  def balance(chars: List[Char]): Boolean = {
    def loop(chars: List[Char], open: Int): Boolean = chars match {
      case Nil => open == 0
      case '(' :: rest => loop(rest, open + 1)
      case ')' :: rest => if (open > 0) loop(rest, open - 1) else false
      case _ :: rest   => loop(rest, open)
    }
    loop(chars, 0)
  }

  /**
   * Exercise 3 Counting Change
   * Write a recursive function that counts how many different ways you can make
   * change for an amount, given a list of coin denominations. For example,
   * there is 1 way to give change for 5 if you have coins with denomiation
   * 2 and 3: 2+3.
   */
  def countChange(money: Int, coins: List[Int]): Int = {
    if (money < 0) 0
    else if (money == 0) 1
    else if (coins.isEmpty) 0
    else {
       countChange(money, coins.tail)  + countChange(money - coins.head, coins)
    }
  }
  
  /**
   * Excerice 4 N-Queens Problem
   * Write a function that provides a solution for n-queens problem if possible
   * Input parameter represents board size and number of queens
   * Output is an array: index represents row number and value represents column number.
   * Example: nQueens(4): [1,3,0,2] or
   * 0 1 0 0
   * 0 0 0 1
   * 1 0 0 0
   * 0 0 1 0
   */

/**
 * Exercise 4: N-Queens
 * Pure functional solution.
 * Returns Option[Array[Int]] where index = row, value = column of the queen.
 */
def nQueens(size: I@@nt): Option[Array[Int]] = {
  if (size <= 0) None
  else {
    // Checks whether a queen can be placed in the given column
    def isSafe(col: Int, queens: List[Int]): Boolean = {
      val row = queens.length
      queens.zipWithIndex.forall { case (qCol, qRow) =>
        qCol != col && math.abs(qCol - col) != row - qRow
      }
    }

    // Recursively places queens row by row
    def place(k: Int): List[List[Int]] = {
      if (k == 0) List(Nil)
      else {
        for {
          queens <- place(k - 1)
          col    <- 0 until size
          if isSafe(col, queens)
        } yield col :: queens
      }
    }

    place(size).headOption.map(_.reverse.toArray)
  }
}
}
```


#### Short summary: 

empty definition using pc, found symbol in pc: 