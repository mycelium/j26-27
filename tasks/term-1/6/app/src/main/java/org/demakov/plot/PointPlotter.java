package org.demakov.plot;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.demakov.model.LabeledPoint;
import org.demakov.model.Point;

public class PointPlotter {
    private static final int LEFT = 90;
    private static final int BOTTOM = 630;
    private static final int SIZE = 540;
    private static final Color INK = new Color(0x172842);
    private static final Color[] COLORS = {
        new Color(0x2563C7), new Color(0xD75813), new Color(0x00836B)
    };

    public void save(List<LabeledPoint> dataset, LabeledPoint prediction, Path output) throws IOException {
        Point query = prediction.point();
        double min = Math.min(query.x(), query.y());
        double max = Math.max(query.x(), query.y());
        Map<String, Color> colors = new LinkedHashMap<>();
        for (LabeledPoint sample : dataset) {
            min = Math.min(min, Math.min(sample.point().x(), sample.point().y()));
            max = Math.max(max, Math.max(sample.point().x(), sample.point().y()));
            colors.computeIfAbsent(sample.label(), label -> COLORS[colors.size() % COLORS.length]);
        }
        double step = Math.max(1, Math.ceil((max - min) / 8));
        double start = Math.floor(min / step) * step - step;
        BufferedImage image = new BufferedImage(920, 710, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
            drawGrid(graphics, start, step);
            double scale = SIZE / (10 * step);
            for (LabeledPoint sample : dataset) {
                int px = LEFT + (int) Math.round((sample.point().x() - start) * scale);
                int py = BOTTOM - (int) Math.round((sample.point().y() - start) * scale);
                graphics.setColor(colors.get(sample.label()));
                graphics.fillOval(px - 8, py - 8, 16, 16);
            }
            int px = LEFT + (int) Math.round((query.x() - start) * scale);
            int py = BOTTOM - (int) Math.round((query.y() - start) * scale);
            graphics.setStroke(new BasicStroke(3));
            graphics.setColor(INK);
            graphics.drawOval(px - 14, py - 14, 28, 28);
            graphics.setColor(colors.get(prediction.label()));
            graphics.fillOval(px - 5, py - 5, 10, 10);
            drawLegend(graphics, colors, prediction);
        } finally {
            graphics.dispose();
        }
        ImageIO.write(image, "png", output.toFile());
    }

    private void drawGrid(Graphics2D graphics, double start, double step) {
        graphics.setColor(INK);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        graphics.drawString("KNN · Классификация точек", LEFT, 46);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        for (int tick = 0; tick <= 10; tick++) {
            int offset = tick * SIZE / 10;
            graphics.setColor(new Color(0xDDE5EE));
            graphics.drawLine(LEFT + offset, BOTTOM, LEFT + offset, BOTTOM - SIZE);
            graphics.drawLine(LEFT, BOTTOM - offset, LEFT + SIZE, BOTTOM - offset);
            graphics.setColor(INK);
            String label = "%.0f".formatted(start + tick * step);
            int width = graphics.getFontMetrics().stringWidth(label);
            graphics.drawString(label, LEFT + offset - width / 2, BOTTOM + 25);
            graphics.drawString(label, LEFT - width - 12, BOTTOM - offset + 5);
        }
        graphics.drawString("x", LEFT + SIZE + 15, BOTTOM + 5);
        graphics.drawString("y", LEFT - 4, BOTTOM - SIZE - 14);
    }

    private void drawLegend(Graphics2D graphics, Map<String, Color> colors, LabeledPoint prediction) {
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        int row = 130;
        for (var entry : colors.entrySet()) {
            graphics.setColor(entry.getValue());
            graphics.fillOval(695, row - 14, 16, 16);
            graphics.setColor(INK);
            graphics.drawString("Класс " + entry.getKey(), 731, row);
            row += 40;
        }
        graphics.drawOval(689, row + 26, 28, 28);
        graphics.drawString("Новая точка", 731, row + 46);
        graphics.drawString("(%s, %s)".formatted(prediction.point().x(), prediction.point().y()), 690, row + 85);
        graphics.setColor(colors.get(prediction.label()));
        graphics.setFont(graphics.getFont().deriveFont(Font.BOLD, 22f));
        graphics.drawString("Прогноз · " + prediction.label(), 690, row + 130);
    }
}
