package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class PlotGenerator {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 650;
    private static final int MARGIN = 70;

    private static final double MIN = 0;
    private static final double MAX = 12;

    private static Color getColor(String label) {
        return switch (label) {
            case "A" -> new Color(52, 120, 200);
            case "B" -> new Color(210, 70, 70);
            case "C" -> new Color(45, 155, 95);
            default -> Color.GRAY;
        };
    }

    private static int screenX(double x) {
        return MARGIN + (int) (
                (x - MIN) / (MAX - MIN)
                        * (WIDTH - 2 * MARGIN)
        );
    }

    private static int screenY(double y) {
        return HEIGHT - MARGIN - (int) (
                (y - MIN) / (MAX - MIN)
                        * (HEIGHT - 2 * MARGIN)
        );
    }

    public static void save(
            List<Point> points,
            Point target,
            String predicted,
            List<Point> neighbors,
            String filename
    ) throws IOException {

        BufferedImage image = new BufferedImage(
                WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g = image.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("K-Nearest Neighbors Classification", 70, 35);

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));

        // Coordinate grid
        for (int i = 0; i <= 12; i++) {
            int x = screenX(i);
            int y = screenY(i);

            g.setColor(new Color(225, 225, 225));

            g.drawLine(x, MARGIN, x, HEIGHT - MARGIN);
            g.drawLine(MARGIN, y, WIDTH - MARGIN, y);

            g.setColor(Color.DARK_GRAY);

            g.drawString(String.valueOf(i),
                    x - 4, HEIGHT - MARGIN + 18);

            g.drawString(String.valueOf(i),
                    MARGIN - 25, y + 4);
        }

        // Axes
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2));

        g.drawLine(MARGIN, MARGIN,
                MARGIN, HEIGHT - MARGIN);

        g.drawLine(MARGIN, HEIGHT - MARGIN,
                WIDTH - MARGIN, HEIGHT - MARGIN);

        g.drawString("X", WIDTH - MARGIN + 15,
                HEIGHT - MARGIN);

        g.drawString("Y", MARGIN, MARGIN - 15);

        // Connections to nearest neighbors
        g.setColor(Color.GRAY);

        g.setStroke(new BasicStroke(
                1.5f,
                BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER,
                10f,
                new float[]{6f, 5f},
                0f
        ));

        for (Point neighbor : neighbors) {
            g.drawLine(
                    screenX(target.x()),
                    screenY(target.y()),
                    screenX(neighbor.x()),
                    screenY(neighbor.y())
            );
        }

        g.setStroke(new BasicStroke(2));

        // Training points
        for (Point point : points) {
            int x = screenX(point.x());
            int y = screenY(point.y());

            g.setColor(getColor(point.label()));
            g.fillOval(x - 6, y - 6, 12, 12);

            if (neighbors.contains(point)) {
                g.setColor(Color.BLACK);
                g.drawOval(x - 10, y - 10, 20, 20);
            }
        }

        // Classified point
        int tx = screenX(target.x());
        int ty = screenY(target.y());

        g.setColor(getColor(predicted));
        g.fillRect(tx - 9, ty - 9, 18, 18);

        g.setColor(Color.BLACK);
        g.drawRect(tx - 9, ty - 9, 18, 18);

        g.drawString("New point: " + predicted,
                tx + 13, ty - 12);

        // Legend
        String[] labels = {"A", "B", "C"};

        for (int i = 0; i < labels.length; i++) {
            int x = 70 + i * 120;

            g.setColor(getColor(labels[i]));
            g.fillOval(x, 615, 12, 12);

            g.setColor(Color.BLACK);
            g.drawString("Class " + labels[i], x + 20, 626);
        }

        g.setColor(Color.BLACK);
        g.drawRect(440, 615, 12, 12);
        g.drawString("New point", 460, 626);

        g.dispose();

        ImageIO.write(image, "png", new File(filename));
    }
}