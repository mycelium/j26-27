package org.example;

record Point(double x, double y, String label) {
  double distanceTo(double x, double y) {
    return Math.hypot(this.x - x, this.y - y);
  }
}
