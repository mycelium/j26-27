package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class Plot {
    private static final Map<Label, Color> COLORS = Map.of(
            Label.A, new Color(0x2463B6),
            Label.B, new Color(0xBA4A2B),
            Label.C, new Color(0x29805B)
    );

    public static void save(List<Point> points, double x, double y,
                            Label label, int k) throws IOException {
        int left = 64, right = 424, top = 60, bottom = 420;

        double min = Math.min(0, Math.min(x, y));
        double max = Math.max(10, Math.max(x, y));
        for (Point point : points) {
            min = Math.min(min, Math.min(point.x(), point.y()));
            max = Math.max(max, Math.max(point.x(), point.y()));
        }
        min = Math.floor(min / 5) * 5;
        max = Math.ceil(max / 5) * 5;

        BufferedImage image = new BufferedImage(500, 500, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 500, 500);
            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            g.drawString("KNN | k = " + k + " | Class: " + label, left, 32);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

            for (int i = 0; i <= 5; i++) {
                double value = min + (max - min) * i / 5;
                int px = pixel(value, min, max, left, right);
                int py = pixel(value, min, max, bottom, top);
                g.setColor(Color.LIGHT_GRAY);
                g.drawLine(px, top, px, bottom);
                g.drawLine(left, py, right, py);

                g.setColor(Color.DARK_GRAY);
                String text = Long.toString(Math.round(value));
                int textWidth = g.getFontMetrics().stringWidth(text);
                g.drawString(text, px - textWidth / 2, bottom + 19);
                g.drawString(text, left - textWidth - 8, py + 4);
            }
            g.drawRect(left, top, right - left, bottom - top);
            g.drawString("x", right + 14, bottom + 4);
            g.drawString("y", left - 4, top - 12);

            for (Point point : points) {
                int px = pixel(point.x(), min, max, left, right);
                int py = pixel(point.y(), min, max, bottom, top);
                g.setColor(COLORS.get(point.label()));
                g.fillOval(px - 6, py - 6, 12, 12);
            }

            int px = pixel(x, min, max, left, right);
            int py = pixel(y, min, max, bottom, top);
            g.setColor(Color.BLACK);
            g.drawOval(px - 9, py - 9, 18, 18);
            g.drawLine(px - 4, py, px + 4, py);
            g.drawLine(px, py - 4, px, py + 4);

            int legendX = left;
            for (Label item : Label.values()) {
                g.setColor(COLORS.get(item));
                g.fillOval(legendX, 463, 12, 12);
                g.setColor(Color.DARK_GRAY);
                g.drawString("Class " + item, legendX + 18, 473);
                legendX += 90;
            }
            g.drawOval(legendX, 463, 12, 12);
            g.drawString("New point (" + label + ")", legendX + 18, 473);
        } finally {
            g.dispose();
        }
        ImageIO.write(image, "png", new File("knn.png"));
    }

    private static int pixel(double value, double min, double max, int start, int end) {
        double fraction = (value - min) / (max - min);
        return start + (int) Math.round(fraction * (end - start));
    }
}
