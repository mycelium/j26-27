package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

/**
 * Простой построитель графика точек с помощью стандартного Java AWT.
 * Сохраняет результат в PNG.
 */
public class Plotter {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int PADDING = 50;
    private static final Color[] CLASS_COLORS = {
            new Color(66, 133, 244),   // синий
            new Color(219, 68, 55),    // красный
            new Color(15, 157, 88),    // зелёный
            new Color(244, 180, 0),    // жёлтый
            new Color(171, 71, 188),   // фиолетовый
            new Color(0, 172, 193)     // бирюзовый
    };

    /**
     * Строит и сохраняет график.
     *
     * @param points        обучающие точки (с метками)
     * @param queryPoint    точка, которую классифицируем (может быть null)
     * @param predictedLabel предсказанный класс queryPoint
     * @param neighbors     ближайшие соседи (для выделения)
     * @param outputPath    путь к PNG-файлу
     */
    public static void plot(List<Point> points,
                            Point queryPoint,
                            String predictedLabel,
                            List<Point> neighbors,
                            String outputPath) throws IOException {

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        // Сглаживание
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Фон
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Находим границы данных
        double minX = points.stream().mapToDouble(Point::getX).min().orElse(0);
        double maxX = points.stream().mapToDouble(Point::getX).max().orElse(1);
        double minY = points.stream().mapToDouble(Point::getY).min().orElse(0);
        double maxY = points.stream().mapToDouble(Point::getY).max().orElse(1);

        if (queryPoint != null) {
            minX = Math.min(minX, queryPoint.getX());
            maxX = Math.max(maxX, queryPoint.getX());
            minY = Math.min(minY, queryPoint.getY());
            maxY = Math.max(maxY, queryPoint.getY());
        }

        // Добавляем небольшой запас
        double rangeX = maxX - minX;
        double rangeY = maxY - minY;
        if (rangeX < 1e-6) rangeX = 1;
        if (rangeY < 1e-6) rangeY = 1;
        minX -= rangeX * 0.1;
        maxX += rangeX * 0.1;
        minY -= rangeY * 0.1;
        maxY += rangeY * 0.1;

        // Функции перевода координат
        final double fMinX = minX, fMaxX = maxX, fMinY = minY, fMaxY = maxY;
        java.util.function.Function<Double, Integer> toScreenX = x ->
                (int) (PADDING + (x - fMinX) / (fMaxX - fMinX) * (WIDTH - 2 * PADDING));
        java.util.function.Function<Double, Integer> toScreenY = y ->
                (int) (HEIGHT - PADDING - (y - fMinY) / (fMaxY - fMinY) * (HEIGHT - 2 * PADDING));

        // Сетка и оси
        g.setColor(new Color(230, 230, 230));
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i <= 10; i++) {
            int x = PADDING + i * (WIDTH - 2 * PADDING) / 10;
            int y = PADDING + i * (HEIGHT - 2 * PADDING) / 10;
            g.drawLine(x, PADDING, x, HEIGHT - PADDING);
            g.drawLine(PADDING, y, WIDTH - PADDING, y);
        }

        g.setColor(Color.DARK_GRAY);
        g.setStroke(new BasicStroke(2));
        g.drawLine(PADDING, HEIGHT - PADDING, WIDTH - PADDING, HEIGHT - PADDING); // X
        g.drawLine(PADDING, PADDING, PADDING, HEIGHT - PADDING);                   // Y

        // Подписи осей
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("X", WIDTH - PADDING + 10, HEIGHT - PADDING + 5);
        g.drawString("Y", PADDING - 15, PADDING - 10);

        // Собираем уникальные классы
        Set<String> labels = new LinkedHashSet<>();
        for (Point p : points) {
            labels.add(p.getLabel());
        }
        Map<String, Color> colorMap = new HashMap<>();
        int idx = 0;
        for (String label : labels) {
            colorMap.put(label, CLASS_COLORS[idx % CLASS_COLORS.length]);
            idx++;
        }

        // Рисуем обучающие точки
        Set<Point> neighborSet = neighbors != null ? new HashSet<>(neighbors) : Collections.emptySet();
        for (Point p : points) {
            int sx = toScreenX.apply(p.getX());
            int sy = toScreenY.apply(p.getY());
            Color c = colorMap.getOrDefault(p.getLabel(), Color.GRAY);

            boolean isNeighbor = neighborSet.contains(p);
            int size = isNeighbor ? 14 : 10;

            g.setColor(c);
            g.fill(new Ellipse2D.Double(sx - size / 2.0, sy - size / 2.0, size, size));

            if (isNeighbor) {
                g.setColor(Color.BLACK);
                g.setStroke(new BasicStroke(2));
                g.draw(new Ellipse2D.Double(sx - size / 2.0 - 2, sy - size / 2.0 - 2, size + 4, size + 4));
            }
        }

        // Рисуем query-точку
        if (queryPoint != null) {
            int sx = toScreenX.apply(queryPoint.getX());
            int sy = toScreenY.apply(queryPoint.getY());

            // Большой крест / звезда
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(3));
            g.drawLine(sx - 12, sy, sx + 12, sy);
            g.drawLine(sx, sy - 12, sx, sy + 12);

            // Круг вокруг
            Color predColor = colorMap.getOrDefault(predictedLabel, Color.MAGENTA);
            g.setColor(predColor);
            g.setStroke(new BasicStroke(2));
            g.draw(new Ellipse2D.Double(sx - 16, sy - 16, 32, 32));

            // Подпись
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.setColor(Color.BLACK);
            String text = String.format("Query → %s", predictedLabel);
            g.drawString(text, sx + 20, sy - 10);
        }

        // Легенда
        int legendX = WIDTH - 180;
        int legendY = 30;
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(Color.BLACK);
        g.drawString("Classes:", legendX, legendY);

        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        int ly = legendY + 25;
        for (Map.Entry<String, Color> e : colorMap.entrySet()) {
            g.setColor(e.getValue());
            g.fillOval(legendX, ly - 10, 14, 14);
            g.setColor(Color.BLACK);
            g.drawString(e.getKey(), legendX + 22, ly);
            ly += 22;
        }

        if (queryPoint != null) {
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2));
            g.drawLine(legendX, ly - 5, legendX + 14, ly - 5);
            g.drawLine(legendX + 7, ly - 12, legendX + 7, ly + 2);
            g.drawString("Query point", legendX + 22, ly);
        }

        // Заголовок
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(new Color(50, 50, 50));
        g.drawString("K-Nearest Neighbors (KNN) Classification", PADDING, 25);

        g.dispose();

        // Сохраняем
        File out = new File(outputPath);
        File parent = out.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        ImageIO.write(image, "PNG", out);
        System.out.println("Plot saved: " + out.getAbsolutePath());
    }
}

