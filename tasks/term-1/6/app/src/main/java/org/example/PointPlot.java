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
import java.util.Locale;
import java.util.Map;

import org.example.KnnClassifier.LabeledPoint;
import org.example.KnnClassifier.Point;

final class PointPlot {
    private static final int LEFT = 78;
    private static final int TOP = 63;
    private static final int SIDE = 470;
    private static final Color TEXT = new Color(0x243447);
    private static final Color GRID = new Color(0xDCE4EA);
    private static final Map<String, Color> COLORS = Map.of(
            "A", new Color(0x1B6CA8), "B", new Color(0xBC4D22), "C", new Color(0x327855));

    static void write(List<LabeledPoint> training, Point query, String predicted, int k, Path path) throws IOException {
        double max = Math.max(Math.abs(query.x()), Math.abs(query.y()));
        for (LabeledPoint sample : training) {
            max = Math.max(max, Math.max(Math.abs(sample.point().x()), Math.abs(sample.point().y())));
        }
        // Нормализуем до расчёта ширины диапазона, чтобы он оставался конечным.
        double scale = Math.max(5, max);
        BufferedImage image = new BufferedImage(760, 590, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            axes(graphics, scale);
            for (LabeledPoint sample : training) {
                int x = coordinate(sample.point().x() / scale);
                int y = coordinate(-sample.point().y() / scale);
                graphics.setColor(COLORS.get(sample.label()));
                graphics.fillOval(LEFT + x - 5, TOP + y - 5, 10, 10);
            }
            diamond(graphics, LEFT + coordinate(query.x() / scale), TOP + coordinate(-query.y() / scale), predicted);
            legend(graphics, predicted, k);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", path.toFile());
    }

    private static void axes(Graphics2D graphics, double scale) {
        graphics.setColor(TEXT);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        graphics.drawString("KNN classification", LEFT, 36);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        for (int step = -2; step <= 2; step++) {
            int x = LEFT + coordinate(step / 2.0);
            int y = TOP + coordinate(-step / 2.0);
            graphics.setColor(GRID);
            graphics.drawLine(x, TOP, x, TOP + SIDE);
            graphics.drawLine(LEFT, y, LEFT + SIDE, y);
            graphics.setColor(TEXT);
            String value = String.format(Locale.ROOT, "%.3g", (step / 2.0) * scale);
            int width = graphics.getFontMetrics().stringWidth(value);
            graphics.drawString(value, x - width / 2, TOP + SIDE + 18);
            graphics.drawString(value, LEFT - width - 8, y + 4);
        }
        graphics.drawRect(LEFT, TOP, SIDE, SIDE);
        graphics.drawString("x", LEFT + SIDE / 2, TOP + SIDE + 37);
        graphics.drawString("y", LEFT - 25, TOP - 10);
    }

    private static int coordinate(double normalized) {
        return (int) Math.round((normalized / 2.2 + 0.5) * SIDE);
    }

    private static void diamond(Graphics2D graphics, int x, int y, String label) {
        int[] xs = {x, x + 10, x, x - 10};
        int[] ys = {y - 10, y, y + 10, y};
        graphics.setColor(COLORS.get(label));
        graphics.fillPolygon(xs, ys, xs.length);
        graphics.setColor(TEXT);
        graphics.setStroke(new BasicStroke(2));
        graphics.drawPolygon(xs, ys, xs.length);
    }

    private static void legend(Graphics2D graphics, String predicted, int k) {
        int x = LEFT + SIDE + 31;
        int y = TOP + 22;
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        for (String label : List.of("A", "B", "C")) {
            graphics.setColor(COLORS.get(label));
            graphics.fillOval(x - 5, y - 5, 10, 10);
            graphics.setColor(TEXT);
            graphics.drawString("Class " + label, x + 18, y + 5);
            y += 30;
        }
        diamond(graphics, x, y + 9, predicted);
        graphics.drawString("Query → " + predicted, x + 18, y + 14);
        graphics.drawString("k = " + k, x + 18, y + 41);
    }
}
