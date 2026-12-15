package org.example;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class App {

    record Point(double x, double y, String category) {}

    public static void main(String[] args) throws IOException {
        List<Point> data = List.of(
                new Point(1, 2, "Alpha"), new Point(3, 1, "Alpha"),
                new Point(2, 3, "Alpha"), new Point(4, 2, "Alpha"),
                new Point(9, 10, "Beta"), new Point(8, 9, "Beta"),
                new Point(10, 8, "Beta"), new Point(7, 10, "Beta"),
                new Point(0, -1, "Gamma"), new Point(-2, -1, "Gamma"),
                new Point(-3, 0, "Gamma"), new Point(-4, -2, "Gamma"));

        double[] target = parseCoordinates(args);
        double tx = target[0], ty = target[1];
        String predicted = classify(data, tx, ty, 3);
        System.out.println("Определенный класс: " + predicted);

        String fileName = "imageCords-(" + tx + "; " + ty + ").png";
        drawChart(data, tx, ty, predicted, fileName);
        System.out.println("Изображение сохранено в файл : " + fileName);
    }

    static double[] parseCoordinates(String[] args) {
        if (args.length >= 1 && args[0].contains(",")) {
            String[] parts = args[0].split(",");
            return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
        }
        if (args.length >= 2) {
            return new double[]{Double.parseDouble(args[0]), Double.parseDouble(args[1])};
        }
        if (args.length == 1) throw new IllegalArgumentException("Нужно 2 координаты");

        Scanner sc = new Scanner(System.in).useLocale(Locale.US);
        while (true) {
            try {
                System.out.println("Введите координату X новой точки: ");
                double x = sc.nextDouble();
                System.out.println("Введите координату Y новой точки: ");
                double y = sc.nextDouble();
                return new double[]{x, y};
            } catch (Exception e) {
                System.out.println("Ошибка: необходимо указать два числа. Повторите ввод.");
                sc.nextLine();
            }
        }
    }


    static String classify(List<Point> data, double tx, double ty, int k) {
        List<Point> sorted = new ArrayList<>(data);
        sorted.sort(Comparator.comparingDouble(p -> Math.hypot(p.x - tx, p.y - ty)));

        Map<String, Integer> votes = new LinkedHashMap<>();
        for (int i = 0; i < k; i++) {
            String category = sorted.get(i).category;
            votes.put(category, votes.getOrDefault(category, 0) + 1);
        }

        return Collections.max(votes.entrySet(), Map.Entry.comparingByValue()).getKey();
    }

    static void drawChart(List<Point> data, double tx, double ty, String predicted, String filePath) throws IOException {
        int size = 700, pad = 70;
        int plotW = size - 2 * pad;
        int plotH = size - 2 * pad - 40;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, size, size);

        double minX = tx, maxX = tx, minY = ty, maxY = ty;
        for (Point p : data) {
            minX = Math.min(minX, p.x); maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y); maxY = Math.max(maxY, p.y);
        }
        double mx = Math.max(1.0, (maxX - minX) * 0.15);
        double my = Math.max(1.0, (maxY - minY) * 0.15);
        minX -= mx; maxX += mx;
        minY -= my; maxY += my;
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 0; i <= 6; i++) {
            int gx = pad + plotW * i / 6;
            int gy = pad + plotH * i / 6;

            g.setColor(new Color(225, 228, 232));
            g.drawLine(gx, pad, gx, pad + plotH);
            g.drawLine(pad, gy, pad + plotW, gy);

            g.setColor(Color.DARK_GRAY);
            g.drawString(String.format("%.1f", minX + (maxX - minX) * i / 6), gx - 10, pad + plotH + 18);
            g.drawString(String.format("%.1f", maxY - (maxY - minY) * i / 6), pad - 35, gy + 4);
        }

        g.setColor(Color.BLACK);
        g.drawRect(pad, pad, plotW, plotH);

        Map<String, Color> colors = Map.of(
                "Alpha",new Color(220, 53, 69),
                "Beta", new Color(13, 110, 253),
                "Gamma", new Color(25, 135, 84)
        );

        for (Point p : data) {
            int px = pad + (int)((p.x - minX) / (maxX - minX) * plotW);
            int py = pad + plotH - (int) ((p.y - minY) / (maxY - minY) * plotH);
            g.setColor(colors.getOrDefault(p.category, Color.GRAY));
            g.fillOval(px - 6, py - 6, 12, 12);
        }

        int qx = pad + (int) ((tx - minX) / (maxX - minX) * plotW);
        int qy = pad + plotH - (int) ((ty - minY) / (maxY - minY) * plotH);

        g.setColor(colors.getOrDefault(predicted, Color.ORANGE));
        g.fillOval(qx - 8, qy - 8, 16, 16);
        g.setStroke(new BasicStroke(2f));
        g.setColor(Color.BLACK);
        g.drawOval(qx - 8, qy - 8, 16, 16);

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("KNN Classification Result: " + predicted, pad, 40);

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        int legY = size - 35;
        String[] labels = {"Alpha", "Beta", "Gamma"};
        for (int i = 0; i < labels.length; i++) {
            int lx = pad + i * 115;
            g.setColor(colors.get(labels[i]));
            g.fillOval(lx, legY - 10, 10, 10);
            g.setColor(Color.BLACK);
            g.drawString(labels[i], lx + 15, legY);
        }

        g.drawString("Новая точка (" + tx +"; " + ty + ")", pad + 380, legY);

        g.dispose();
        ImageIO.write(img, "png", new File(filePath));
    }
}
