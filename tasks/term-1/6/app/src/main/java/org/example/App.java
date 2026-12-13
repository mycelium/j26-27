package org.example;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import javax.imageio.ImageIO;

public class App {
    private static final int K = 3;

    private static final List<LabeledPoint> TRAINING_POINTS = Arrays.asList(
            new LabeledPoint(-6, -2, "Blue"),
            new LabeledPoint(-4.5, 0, "Blue"),
            new LabeledPoint(-3, -3.5, "Blue"),
            new LabeledPoint(-2, -1, "Blue"),
            new LabeledPoint(-5, 2, "Blue"),
            new LabeledPoint(-1.5, 1, "Blue"),
            new LabeledPoint(-3.2, 2.8, "Blue"),
            new LabeledPoint(0.5, -2, "Blue"),

            new LabeledPoint(2, -3, "Green"),
            new LabeledPoint(4.5, -1, "Green"),
            new LabeledPoint(6, -2.5, "Green"),
            new LabeledPoint(3, 0.5, "Green"),
            new LabeledPoint(5, 2, "Green"),
            new LabeledPoint(1, -0.5, "Green"),
            new LabeledPoint(2.5, 2.5, "Green"),
            new LabeledPoint(7, 0.5, "Green"),

            new LabeledPoint(-3, 5, "Orange"),
            new LabeledPoint(-1, 4, "Orange"),
            new LabeledPoint(0, 6.5, "Orange"),
            new LabeledPoint(2, 5, "Orange"),
            new LabeledPoint(3.5, 4, "Orange"),
            new LabeledPoint(1, 2.8, "Orange"),
            new LabeledPoint(-2, 7, "Orange"),
            new LabeledPoint(0.5, 4.5, "Orange")
    );

    static class Point {
        final double x;
        final double y;

        Point(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    static class LabeledPoint extends Point {
        final String label;

        LabeledPoint(double x, double y, String label) {
            super(x, y);
            this.label = label;
        }
    }

    static String classify(Point query, List<LabeledPoint> points, int k) {
        if (k < 1 || k > points.size()) {
            throw new IllegalArgumentException("Invalid number of neighbors");
        }

        double[] distances = new double[points.size()];
        boolean[] used = new boolean[points.size()];
        String[] neighbors = new String[k];

        for (int i = 0; i < points.size(); i++) {
            LabeledPoint point = points.get(i);
            double dx = point.x - query.x;
            double dy = point.y - query.y;
            distances[i] = dx * dx + dy * dy;
        }

        for (int i = 0; i < k; i++) {
            int closest = -1;

            for (int j = 0; j < points.size(); j++) {
                if (!used[j] && (closest == -1 || distances[j] < distances[closest])) {
                    closest = j;
                }
            }

            used[closest] = true;
            neighbors[i] = points.get(closest).label;
        }

        String winner = neighbors[0];
        int bestVotes = 0;

        for (int i = 0; i < k; i++) {
            int votes = 0;

            for (int j = 0; j < k; j++) {
                if (neighbors[i].equals(neighbors[j])) {
                    votes++;
                }
            }

            if (votes > bestVotes) {
                bestVotes = votes;
                winner = neighbors[i];
            }
        }

        return winner;
    }

    public static void main(String[] args) throws IOException {
        Scanner input = new Scanner(System.in);
        input.useLocale(Locale.US);

        System.out.println("Enter x and y, for example: -4 -1");

        if (!input.hasNextDouble()) {
            System.out.println("Enter a number for x.");
            return;
        }
        double x = input.nextDouble();

        if (!input.hasNextDouble()) {
            System.out.println("Enter a number for y.");
            return;
        }
        double y = input.nextDouble();

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            System.out.println("Coordinates must be finite.");
            return;
        }

        Point query = new Point(x, y);
        String label = classify(query, TRAINING_POINTS, K);
        System.out.println("Predicted class: " + label);

        File output = new File("app/knn.png");
        savePlot(query, label, output);
        System.out.println("Plot saved to " + output.getAbsolutePath());
    }

    private static Color colorFor(String label) {
        if (label.equals("Blue")) {
            return Color.BLUE;
        }
        if (label.equals("Green")) {
            return new Color(0, 140, 70);
        }
        return Color.ORANGE;
    }

    private static void savePlot(Point query, String predictedLabel, File output)
            throws IOException {
        int left = 75;
        int top = 50;
        int size = 440;
        int padding = 18;
        int right = left + size;
        int bottom = top + size;

        double min = Math.min(0, Math.min(query.x, query.y));
        double max = Math.max(0, Math.max(query.x, query.y));

        for (LabeledPoint point : TRAINING_POINTS) {
            min = Math.min(min, Math.min(point.x, point.y));
            max = Math.max(max, Math.max(point.x, point.y));
        }

        double halfMin = min / 2;
        double halfRange = max / 2 - halfMin;
        double scale = (size - 2 * padding) / halfRange;

        BufferedImage image = new BufferedImage(770, 550, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        double step = Math.max(2, 2 * Math.ceil(halfRange / 10));
        int firstTick = (int) Math.ceil(min / step);
        int lastTick = (int) Math.floor(max / step);
        String tickFormat = step >= 1_000_000 ? "%.0e" : "%.0f";

        for (int tick = firstTick; tick <= lastTick; tick++) {
            if (tick == 0) {
                continue;
            }

            double value = tick * step;
            int offset = padding + (int) Math.round((value / 2 - halfMin) * scale);
            int x = left + offset;
            int y = bottom - offset;

            graphics.setColor(new Color(230, 230, 230));
            graphics.drawLine(x, top, x, bottom);
            graphics.drawLine(left, y, right, y);

            graphics.setColor(Color.DARK_GRAY);
            String number = String.format(Locale.US, tickFormat, value);
            int textWidth = graphics.getFontMetrics().stringWidth(number);
            graphics.drawString(number, x - textWidth / 2, bottom + 18);
            graphics.drawString(number, left - textWidth - 8, y + 4);
        }

        graphics.setColor(Color.LIGHT_GRAY);
        graphics.drawRect(left, top, size, size);

        int zeroOffset = padding + (int) Math.round(-halfMin * scale);
        int zeroX = left + zeroOffset;
        int zeroY = bottom - zeroOffset;

        graphics.setColor(Color.DARK_GRAY);
        graphics.drawLine(left, zeroY, right, zeroY);
        graphics.drawLine(zeroX, top, zeroX, bottom);
        graphics.drawString("0", zeroX + 5, zeroY + 14);
        graphics.drawString("x", right + 8, zeroY + 4);
        graphics.drawString("y", zeroX + 5, top - 8);
        graphics.drawString("KNN (k = " + K + ")", left, 25);

        for (LabeledPoint point : TRAINING_POINTS) {
            int px = left + padding + (int) Math.round((point.x / 2 - halfMin) * scale);
            int py = bottom - padding - (int) Math.round((point.y / 2 - halfMin) * scale);

            graphics.setColor(colorFor(point.label));
            graphics.fillOval(px - 5, py - 5, 10, 10);
        }

        int queryX = left + padding + (int) Math.round((query.x / 2 - halfMin) * scale);
        int queryY = bottom - padding - (int) Math.round((query.y / 2 - halfMin) * scale);

        graphics.setColor(Color.BLACK);
        graphics.drawLine(queryX - 7, queryY, queryX + 7, queryY);
        graphics.drawLine(queryX, queryY - 7, queryX, queryY + 7);

        String[] labels = {"Blue", "Green", "Orange"};
        int legendX = right + 32;
        int legendY = top + 20;

        for (String label : labels) {
            graphics.setColor(colorFor(label));
            graphics.fillOval(legendX, legendY - 8, 10, 10);
            graphics.setColor(Color.BLACK);
            graphics.drawString(label, legendX + 18, legendY);
            legendY += 24;
        }

        graphics.drawString("+ Input point: " + predictedLabel, legendX, legendY);
        graphics.dispose();
        ImageIO.write(image, "png", output);
    }
}