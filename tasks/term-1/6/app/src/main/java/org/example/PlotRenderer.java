package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class PlotRenderer {
    private static final int WIDTH = 640;
    private static final int HEIGHT = 680;
    private static final int PAD_LEFT = 70;
    private static final int PAD_RIGHT = 70;
    private static final int PAD_TOP = 105;
    private static final int PAD_BOTTOM = 75;

    private static final Color TEXT_COLOR = new Color(45, 55, 72);
    private static final Color GRID_COLOR = new Color(224, 231, 239);
    private static final Color BORDER_COLOR = new Color(60, 68, 78);

    private static final Color[] PALETTE = {
            new Color(37, 99, 235),   // Blue
            new Color(217, 79, 43),   // Terracotta
            new Color(26, 135, 92),   // Emerald
            new Color(147, 51, 234),  // Purple
            new Color(217, 119, 6)    // Amber
    };

    public static void render(
            KnnClassifier classifier,
            Point queryPoint,
            String predictedLabel,
            File outputFile
    ) throws IOException {
        List<LabeledPoint> data = classifier.getTrainingData();

        List<String> labels = data.stream()
                .map(LabeledPoint::label)
                .distinct()
                .sorted()
                .toList();
        Map<String, Color> colorMap = new LinkedHashMap<>();
        for (int i = 0; i < labels.size(); i++) {
            colorMap.put(labels.get(i), PALETTE[i % PALETTE.length]);
        }

        // Вычисляем аккуратные границы осей, кратные 2
        double minX = queryPoint.x(), maxX = queryPoint.x();
        double minY = queryPoint.y(), maxY = queryPoint.y();
        for (LabeledPoint lp : data) {
            minX = Math.min(minX, lp.point().x());
            maxX = Math.max(maxX, lp.point().x());
            minY = Math.min(minY, lp.point().y());
            maxY = Math.max(maxY, lp.point().y());
        }

        double axisMinX = Math.min(0.0, Math.floor(minX / 2.0) * 2.0);
        double axisMaxX = Math.max(10.0, Math.ceil((maxX + 0.5) / 2.0) * 2.0);
        double axisMinY = Math.min(0.0, Math.floor(minY / 2.0) * 2.0);
        double axisMaxY = Math.max(10.0, Math.ceil((maxY + 0.5) / 2.0) * 2.0);

        int plotWidth = WIDTH - PAD_LEFT - PAD_RIGHT;
        int plotHeight = HEIGHT - PAD_TOP - PAD_BOTTOM;

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Белый фон
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Заголовок по центру
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.setColor(TEXT_COLOR);
        String title = String.format(Locale.US, "K-Nearest Neighbors (k = %d)", classifier.getK());
        FontMetrics titleFm = g.getFontMetrics();
        int titleX = (WIDTH - titleFm.stringWidth(title)) / 2;
        g.drawString(title, titleX, 38);

        // Горизонтальная легенда под заголовком
        drawTopLegend(g, colorMap, predictedLabel, 72);

        // Сетка и подписи делений
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        FontMetrics tickFm = g.getFontMetrics();
        int ticks = 5;

        g.setStroke(new BasicStroke(1.0f));
        for (int i = 0; i <= ticks; i++) {
            double ratio = i / (double) ticks;

            // Вертикальная сетка и подписи X
            int xPx = PAD_LEFT + (int) Math.round(ratio * plotWidth);
            double xVal = axisMinX + ratio * (axisMaxX - axisMinX);
            if (i > 0 && i < ticks) {
                g.setColor(GRID_COLOR);
                g.drawLine(xPx, PAD_TOP, xPx, PAD_TOP + plotHeight);
            }
            String xLabel = formatTick(xVal);
            g.setColor(TEXT_COLOR);
            g.drawString(xLabel, xPx - tickFm.stringWidth(xLabel) / 2, PAD_TOP + plotHeight + 22);

            // Горизонтальная сетка и подписи Y
            int yPx = PAD_TOP + plotHeight - (int) Math.round(ratio * plotHeight);
            double yVal = axisMinY + ratio * (axisMaxY - axisMinY);
            if (i > 0 && i < ticks) {
                g.setColor(GRID_COLOR);
                g.drawLine(PAD_LEFT, yPx, PAD_LEFT + plotWidth, yPx);
            }
            String yLabel = formatTick(yVal);
            g.setColor(TEXT_COLOR);
            g.drawString(yLabel, PAD_LEFT - tickFm.stringWidth(yLabel) - 10, yPx + 5);
        }

        // Рамка графика
        g.setColor(BORDER_COLOR);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRect(PAD_LEFT, PAD_TOP, plotWidth, plotHeight);

        // Подписи осей X и Y по центру
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(TEXT_COLOR);
        g.drawString("X", PAD_LEFT + plotWidth / 2 - 4, PAD_TOP + plotHeight + 48);
        g.drawString("Y", 22, PAD_TOP + plotHeight / 2 + 5);

        // Обучающие точки (плоские круги без обводки)
        int r = 7;
        for (LabeledPoint lp : data) {
            int px = toScreenX(lp.point().x(), axisMinX, axisMaxX, plotWidth);
            int py = toScreenY(lp.point().y(), axisMinY, axisMaxY, plotHeight);
            g.setColor(colorMap.get(lp.label()));
            g.fillOval(px - r, py - r, r * 2, r * 2);
        }

        // Новая точка (белый круг с чёрной обводкой и крестиком)
        int qx = toScreenX(queryPoint.x(), axisMinX, axisMaxX, plotWidth);
        int qy = toScreenY(queryPoint.y(), axisMinY, axisMaxY, plotHeight);
        int qr = 9;
        g.setColor(Color.WHITE);
        g.fillOval(qx - qr, qy - qr, qr * 2, qr * 2);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2.0f));
        g.drawOval(qx - qr, qy - qr, qr * 2, qr * 2);
        int cross = 5;
        g.drawLine(qx - cross, qy, qx + cross, qy);
        g.drawLine(qx, qy - cross, qx, qy + cross);

        g.dispose();
        ImageIO.write(image, "png", outputFile);
    }

    private static void drawTopLegend(
            Graphics2D g,
            Map<String, Color> colorMap,
            String predictedLabel,
            int y
    ) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();

        int iconSize = 12;
        int gapIconText = 7;
        int gapItems = 22;

        String newPointText = "New Point: " + predictedLabel;

        // Считаем общую ширину легенды для центрирования
        int totalWidth = 0;
        for (String label : colorMap.keySet()) {
            totalWidth += iconSize + gapIconText + fm.stringWidth(label) + gapItems;
        }
        totalWidth += iconSize + gapIconText + fm.stringWidth(newPointText);

        int x = (WIDTH - totalWidth) / 2;

        for (Map.Entry<String, Color> entry : colorMap.entrySet()) {
            g.setColor(entry.getValue());
            g.fillOval(x, y - iconSize + 2, iconSize, iconSize);
            g.setColor(TEXT_COLOR);
            g.drawString(entry.getKey(), x + iconSize + gapIconText, y);
            x += iconSize + gapIconText + fm.stringWidth(entry.getKey()) + gapItems;
        }

        // Значок новой точки в легенде
        g.setColor(Color.WHITE);
        g.fillOval(x, y - iconSize + 2, iconSize, iconSize);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(x, y - iconSize + 2, iconSize, iconSize);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString(newPointText, x + iconSize + gapIconText, y);
    }

    private static String formatTick(double val) {
        if (Math.abs(val - Math.rint(val)) < 1e-6 && Math.abs(val) >= 10.0) {
            return String.format(Locale.US, "%.0f", val);
        }
        return String.format(Locale.US, "%.1f", val);
    }

    private static int toScreenX(double x, double minX, double maxX, int plotWidth) {
        return PAD_LEFT + (int) Math.round((x - minX) / (maxX - minX) * plotWidth);
    }

    private static int toScreenY(double y, double minY, double maxY, int plotHeight) {
        return PAD_TOP + plotHeight - (int) Math.round((y - minY) / (maxY - minY) * plotHeight);
    }
}