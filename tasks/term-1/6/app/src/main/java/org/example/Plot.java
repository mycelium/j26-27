package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

class Plot {
    private static final Color ink = new Color(0x192C44);

    static void save(List<Point> points, List<Point> neighbors, Point query) throws IOException {
        BufferedImage image = new BufferedImage(800, 880, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 800, 880);
        g.setColor(ink);
        g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString("KNN   /   k = " + neighbors.size(), 60, 53);
        g.setFont(new Font("SansSerif", Font.PLAIN, 22));
        g.drawString("(" + query.x() + ", " + query.y() + ")  →  " + query.label(), 480, 52);

        double left = Math.min(0, Math.floor(query.x()) - 1);
        double bottom = Math.min(0, Math.floor(query.y()) - 1);
        double width = Math.max(10, Math.ceil(query.x()) + 1) - left;
        double height = Math.max(10, Math.ceil(query.y()) + 1) - bottom;
        double step = Math.ceil(Math.max(width, height) / 10);

        g.setFont(new Font("SansSerif", Font.PLAIN, 16));
        for (int i = 0; i <= 10; i++) {
            int x = 80 + i * 66;
            int y = 770 - i * 66;
            g.setColor(new Color(0xDFE6EF));
            g.drawLine(x, 110, x, 770);
            g.drawLine(80, y, 740, y);
            g.setColor(ink);
            g.drawString("%.0f".formatted(left + i * step), x - 5, 798);
            g.drawString("%.0f".formatted(bottom + i * step), 43, y + 6);
        }
        g.drawString("X", 760, 775);
        g.drawString("Y", 75, 92);

        int queryX = 80 + (int) Math.round((query.x() - left) / step * 66);
        int queryY = 770 - (int) Math.round((query.y() - bottom) / step * 66);
        g.setStroke(new BasicStroke(2));
        for (Point point : points) {
            int x = 80 + (int) Math.round((point.x() - left) / step * 66);
            int y = 770 - (int) Math.round((point.y() - bottom) / step * 66);
            if (neighbors.contains(point)) {
                g.setColor(new Color(0x9CAABC));
                g.drawLine(queryX, queryY, x, y);
                g.setColor(ink);
                g.drawOval(x - 15, y - 15, 30, 30);
            }
            marker(g, x, y, point.label());
        }
        marker(g, queryX, queryY, "Query");

        g.setFont(new Font("SansSerif", Font.PLAIN, 19));
        int position = 98;
        for (String label : List.of("A", "B", "C", "Query")) {
            marker(g, position, 840, label);
            g.setColor(ink);
            g.drawString(label, position + 22, 847);
            position += 176;
        }
        g.dispose();
        ImageIO.write(image, "png", new File("knn.png"));
    }

    private static void marker(Graphics2D g, int x, int y, String label) {
        switch (label) {
            case "A" -> {
                g.setColor(new Color(0x2764CC));
                g.fillOval(x - 9, y - 9, 18, 18);
            }
            case "B" -> {
                g.setColor(new Color(0xDB622B));
                g.fillRect(x - 8, y - 8, 16, 16);
            }
            case "C" -> {
                g.setColor(new Color(0x008674));
                g.fillPolygon(new int[]{x, x - 11, x + 11}, new int[]{y - 11, y + 8, y + 8}, 3);
            }
            default -> {
                g.setColor(ink);
                g.setStroke(new BasicStroke(5));
                g.drawLine(x - 8, y - 8, x + 8, y + 8);
                g.drawLine(x - 8, y + 8, x + 8, y - 8);
                g.setStroke(new BasicStroke(2));
            }
        }
    }
}
