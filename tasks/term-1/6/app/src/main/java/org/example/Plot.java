package org.example;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

final class Plot {
  private static final int LEFT = 72;
  private static final int TOP = 108;
  private static final int SIZE = 780;
  private static final Color INK = new Color(0x192D42);
  private static final Map<String, Color> COLORS = Map.of(
          "A", new Color(0x3264CF), "B", new Color(0xDA6021), "C", new Color(0x008574));

  static void save(List<Point> points, KnnClassifier.Prediction prediction, Path output) throws IOException {
    Point query = prediction.point();
    var image = new BufferedImage(912, 952, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = image.createGraphics();
    try {
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setColor(Color.WHITE);
      g.fillRect(0, 0, image.getWidth(), image.getHeight());
      drawHeader(g, query, prediction.neighbors().size());

      Scale scale = scaleFor(points, query);
      drawGrid(g, scale);
      int x = scale.x(query.x());
      int y = scale.y(query.y());
      g.setColor(INK);
      g.setStroke(new BasicStroke(2));
      for (Point neighbor : prediction.neighbors()) {
        int nx = scale.x(neighbor.x());
        int ny = scale.y(neighbor.y());
        g.drawLine(x, y, nx, ny);
      }
      for (Point point : points) {
        int px = scale.x(point.x());
        int py = scale.y(point.y());
        g.setColor(COLORS.get(point.label()));
        g.fillOval(px - 6, py - 6, 12, 12);
        g.setColor(Color.WHITE);
        g.drawOval(px - 6, py - 6, 12, 12);
      }
      g.setColor(INK);
      for (Point neighbor : prediction.neighbors()) {
        g.drawOval(scale.x(neighbor.x()) - 10, scale.y(neighbor.y()) - 10, 20, 20);
      }
      drawQuery(g, x, y);
    } finally {
      g.dispose();
    }
    ImageIO.write(image, "png", output.toFile());
  }

  // Общий масштаб по обеим осям сохраняет соотношение расстояний
  private static Scale scaleFor(List<Point> points, Point query) {
    double min = Math.min(query.x(), query.y());
    double max = Math.max(query.x(), query.y());
    for (Point point : points) {
      min = Math.min(min, Math.min(point.x(), point.y()));
      max = Math.max(max, Math.max(point.x(), point.y()));
    }
    return new Scale(Math.floor(min - 0.5), Math.ceil(max + 0.5));
  }

  private record Scale(double min, double max) {
    int offset(double value) {
      return (int) Math.round((value - min) / (max - min) * SIZE);
    }

    int x(double value) {
      return LEFT + offset(value);
    }

    int y(double value) {
      return TOP + SIZE - offset(value);
    }
  }

  private static void drawHeader(Graphics2D g, Point query, int k) {
    g.setColor(INK);
    g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
    g.drawString("Метод ближайших соседей", LEFT, 44);
    g.setFont(g.getFont().deriveFont(Font.PLAIN, 18));
    g.drawString("Точка (" + query.x() + ", " + query.y() + ")     k = " + k
            + "     Класс " + query.label(), LEFT, 77);

    int x = 548;
    for (String label : List.of("A", "B", "C")) {
      g.setColor(COLORS.get(label));
      g.fillOval(x - 7, 30, 14, 14);
      g.setColor(INK);
      g.drawString(label, x + 14, 44);
      x += 56;
    }
    drawQuery(g, x, 37);
    g.drawString("Новая точка", x + 18, 44);
  }

  private static void drawQuery(Graphics2D g, int x, int y) {
    g.setColor(INK);
    g.fillPolygon(new int[]{x, x + 12, x, x - 12}, new int[]{y - 12, y, y + 12, y}, 4);
  }

  private static void drawGrid(Graphics2D g, Scale scale) {
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
    double step = Math.ceil((scale.max() - scale.min()) / 14);
    for (double tick = scale.min(); tick <= scale.max(); tick += step) {
      int x = scale.x(tick);
      int y = scale.y(tick);
      g.setColor(new Color(0xDEE5EC));
      g.drawLine(x, TOP, x, TOP + SIZE);
      g.drawLine(LEFT, y, LEFT + SIZE, y);
      g.setColor(INK);
      String label = String.format("%.0f", tick);
      int width = g.getFontMetrics().stringWidth(label);
      g.drawString(label, x - width / 2, TOP + SIZE + 26);
      g.drawString(label, LEFT - width - 12, y + 5);
    }
    g.drawString("x", LEFT + SIZE + 24, TOP + SIZE + 4);
    g.drawString("y", LEFT - 4, TOP - 12);
  }
}
