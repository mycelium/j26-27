package starkova.knn;

import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

public class App {
    record Sample(double x, double y, String label) {}

    private static final int DEFAULT_K = 3;
    private static final List<Sample> SAMPLES = List.of(
            new Sample(1, 2, "A"), new Sample(2, 1, "A"),
            new Sample(2, 3, "A"), new Sample(3, 2, "A"),
            new Sample(4, 7, "B"), new Sample(5, 6, "B"),
            new Sample(5, 8, "B"), new Sample(6, 7, "B"),
            new Sample(7, 2, "C"), new Sample(8, 1, "C"),
            new Sample(8, 3, "C"), new Sample(9, 2, "C"));

    private static final Map<String, Color> COLORS = Map.of(
            "A", new Color(38, 101, 182),
            "B", new Color(202, 99, 22),
            "C", new Color(26, 132, 91));

    public static void main(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Usage: knn <x> <y> [k]");
            return;
        }

        double x;
        double y;
        try {
            x = Double.parseDouble(args[0]);
            y = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            System.err.println("Coordinates must be numbers, for example: 2.4 2.2");
            return;
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            System.err.println("Coordinates must be finite.");
            return;
        }

        int k;
        try {
            k = args.length == 3 ? Integer.parseInt(args[2]) : DEFAULT_K;
        } catch (NumberFormatException e) {
            System.err.println("k must be an integer.");
            return;
        }
        if (k < 1 || k > SAMPLES.size()) {
            System.err.printf("k must be between 1 and %d.%n", SAMPLES.size());
            return;
        }

        String label = classify(SAMPLES, x, y, k);
        System.out.printf("Predicted class: %s (k=%d)%n", label, k);

        Path image = Path.of("knn.png");
        drawPlot(image, x, y, label, k);
        System.out.println("Plot: " + image.toAbsolutePath());
    }

    static String classify(List<Sample> samples, double x, double y, int k) {
        if (k < 1 || k > samples.size()) {
            throw new IllegalArgumentException("k must be between 1 and the sample size.");
        }

        var neighbors = new ArrayList<>(samples);
        neighbors.sort(Comparator.comparingDouble(
                sample -> Math.hypot(sample.x() - x, sample.y() - y)));

        var votes = new LinkedHashMap<String, Integer>();
        for (var neighbor : neighbors.subList(0, k)) {
            String label = neighbor.label();
            votes.put(label, votes.getOrDefault(label, 0) + 1);
        }

        // Classes enter the map in distance order, so the closest wins a tie.
        String winner = neighbors.getFirst().label();
        for (String label : votes.keySet()) {
            if (votes.get(label) > votes.get(winner)) {
                winner = label;
            }
        }
        return winner;
    }

    private static void drawPlot(Path file, double x, double y, String label, int k)
            throws IOException {
        int left = 70;
        int top = 60;
        int size = 400;
        int bottom = top + size;
        double minX = Math.min(0, x);
        double minY = Math.min(0, y);
        double rangeX = Math.max(10, x) - minX;
        double rangeY = Math.max(10, y) - minY;

        var image = new BufferedImage(680, 520, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            graphics.setColor(Color.BLACK);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            graphics.drawString("K-nearest neighbors (k=" + k + ")", left, 32);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

            for (int tick = 0; tick <= 5; tick++) {
                double fraction = tick / 5.0;
                int offset = tick * size / 5;
                graphics.setColor(new Color(225, 228, 232));
                graphics.drawLine(left + offset, top, left + offset, bottom);
                graphics.drawLine(left, bottom - offset, left + size, bottom - offset);
                graphics.setColor(Color.DARK_GRAY);
                String tickX = String.format(Locale.ROOT, "%.3g", minX + fraction * rangeX);
                String tickY = String.format(Locale.ROOT, "%.3g", minY + fraction * rangeY);
                graphics.drawString(tickX, left + offset - 10, bottom + 20);
                int tickWidth = graphics.getFontMetrics().stringWidth(tickY);
                graphics.drawString(tickY, left - tickWidth - 8, bottom - offset + 4);
            }
            graphics.setColor(Color.DARK_GRAY);
            graphics.drawRect(left, top, size, size);
            graphics.drawString("x", left + size + 22, bottom + 20);
            graphics.drawString("y", left - 12, top - 8);

            for (var sample : SAMPLES) {
                int px = left + (int) Math.round((sample.x() - minX) / rangeX * size);
                int py = bottom - (int) Math.round((sample.y() - minY) / rangeY * size);
                graphics.setColor(COLORS.get(sample.label()));
                graphics.fillOval(px - 6, py - 6, 12, 12);
            }

            int px = left + (int) Math.round((x - minX) / rangeX * size);
            int py = bottom - (int) Math.round((y - minY) / rangeY * size);
            graphics.setColor(Color.BLACK);
            graphics.drawLine(px - 7, py - 7, px + 7, py + 7);
            graphics.drawLine(px - 7, py + 7, px + 7, py - 7);

            int legendY = 76;
            for (String classLabel : List.of("A", "B", "C")) {
                graphics.setColor(COLORS.get(classLabel));
                graphics.fillOval(515, legendY - 9, 10, 10);
                graphics.setColor(Color.BLACK);
                graphics.drawString("Class " + classLabel, 535, legendY);
                legendY += 24;
            }
            graphics.drawString("x  New point: " + label, 515, legendY);
        } finally {
            graphics.dispose();
        }

        ImageIO.write(image, "png", file.toFile());
    }
}
