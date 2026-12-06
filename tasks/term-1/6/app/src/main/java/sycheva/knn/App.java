package sycheva.knn;

import java.util.*;
import java.util.List;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

public class App {

    record Point(double x, double y, String label) {}

    static final int SIZE = 600;
    static final double MAX = 10.0;
    static final double MIN = -1.0;

    static int toPixelX(double x) {
        return (int) ((x - MIN) / (MAX - MIN) * SIZE);
    }

    static int toPixelY(double y) {
        return (int) (SIZE - (y - MIN) / (MAX - MIN) * SIZE);
    }

    static List<Point> generateDataset(int pointsPerClass, Random random){
        String[] labels = {"A", "B", "C"};
        double[][] centers = {{2, 2}, {7, 3}, {4, 7}};
        List<Point> points = new ArrayList<>();

        for (int c = 0; c < labels.length; c++){
            double centerX = centers[c][0];
            double centerY = centers[c][1];

            for (int i = 0; i < pointsPerClass; i++){
                double x = centerX + random.nextGaussian(); 
                double y = centerY + random.nextGaussian();
                points.add(new Point(x, y, labels[c]));
            }
        }
        return points;
    }

    static double distance(Point p, double x, double y){
        return Math.sqrt((p.x() - x) * (p.x() - x) + (p.y() - y) * (p.y() - y));
    }

    static String classify(List<Point> dataset, double x, double y, int k){
        List<Point> sorted = new ArrayList<>(dataset);
        sorted.sort(Comparator.comparingDouble(p -> distance(p, x, y)));

        Map<String, Integer> votes = new HashMap<>();
        for (int i = 0; i < Math.min(k, sorted.size()); i++){
            votes.merge(sorted.get(i).label(), 1, Integer::sum);
        }

        String best = null;
        int bestCnt = 0;
        for (Map.Entry<String, Integer> entry : votes.entrySet()){
            if (entry.getValue() > bestCnt ){
                best = entry.getKey();
                bestCnt = entry.getValue();
            }
        }
        return best;
    }

    static void drawPlot(List<Point> dataset, double x, double y, String label, String fileName) throws IOException {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, SIZE, SIZE);

        Map<String, Color> colors = Map.of("A", Color.RED, "B", Color.GREEN, "C", Color.BLUE);

        for (Point p : dataset){
            g.setColor(colors.get(p.label()));
            g.fillOval(toPixelX(p.x()) - 4, toPixelY(p.y()) - 4, 8, 8);
        }

        int px = toPixelX(x);
        int py = toPixelY(y);
        g.setColor(colors.get(label));
        g.fillOval(px - 8, py - 8, 16, 16);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2));
        g.drawOval(px - 8, py - 8, 16, 16);

        g.setFont(new Font("SansSerif", Font.PLAIN, 16));
        String[] labels = {"A", "B", "C"};
        for (int i = 0; i < labels.length; i++) {
            int ly = 25 + i * 25;                      
            g.setColor(colors.get(labels[i]));
            g.fillOval(15, ly - 10, 12, 12);            
            g.setColor(Color.BLACK);
            g.drawString("Класс " + labels[i], 35, ly); 
        }

        g.drawString(String.format(Locale.US,"(%.1f, %.1f) -> %s", x, y, label), px + 12, py - 12);

        g.dispose();
        ImageIO.write(image, "png", new File(fileName));

    }

    public static void main(String[] args) {
        Random random = new Random(42);
        List<Point> dataset = generateDataset(30, random);

        if (args.length < 3){
            System.out.println("Использование: <x> <y> <k>");
            return;
        }

        double x = Double.parseDouble(args[0]);
        double y = Double.parseDouble(args[1]);
        int k = Integer.parseInt(args[2]);

        if (k <= 0) {
            System.out.println("Количество соседей должно быть больше нуля.");
            return;
        }

        String label = classify(dataset, x, y, k);
        System.out.printf("Точка (%.2f, %.2f), k = %d -> класс %s%n", x, y, k, label);

        try {
            drawPlot(dataset, x, y, label, "knn.png");
            System.out.println("График сохранён в knn.png");
        } catch (IOException e) {
            System.out.println("Не удалось сохранить график: " + e.getMessage());
        }
    }
}
