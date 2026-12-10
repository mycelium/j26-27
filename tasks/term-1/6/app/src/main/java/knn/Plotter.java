package knn;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import java.util.Map;
import java.util.TreeMap;

public class Plotter {
    private static final int WINDOW_WIDTH = 900;
    private static final int WINDOW_HEIGHT = 800;
    private static final int PADDING = 55;
    private static final int LEGEND_HEIGHT = 85;
    private static final int TRAINING_POINT_SIZE = 7;
    private static final int TEST_POINT_SIZE = 10;
    private static final int TRAINING_ALPHA = 105;

    public static void saveResults(
            LabeledPoint[] trainingData,
            LabeledPoint[] testData,
            KnnClassifier classifier,
            Path output
    ) throws IOException {
        validateInput(trainingData, testData, classifier);
        DatasetPanel panel = new DatasetPanel(trainingData, testData, classifier);
        panel.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);

        BufferedImage image = new BufferedImage(WINDOW_WIDTH, WINDOW_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();

        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (!ImageIO.write(image, "png", output.toFile())) {
            throw new IOException("No PNG writer is available.");
        }
    }

    public static void showResults(
            LabeledPoint[] trainingData,
            LabeledPoint[] testData,
            KnnClassifier classifier
    ) {
        validateInput(trainingData, testData, classifier);
        if (GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Cannot open a plot in a headless environment.");
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("KNN: training and predictions");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
            frame.setLocationRelativeTo(null);
            frame.add(new DatasetPanel(trainingData, testData, classifier));
            frame.setVisible(true);
        });
    }

    private static void validateInput(
            LabeledPoint[] trainingData,
            LabeledPoint[] testData,
            KnnClassifier classifier
    ) {
        if (trainingData == null || trainingData.length == 0) {
            throw new IllegalArgumentException("Training data must not be empty.");
        }
        if (testData == null || testData.length == 0) {
            throw new IllegalArgumentException("Test data must not be empty.");
        }
        if (classifier == null) {
            throw new IllegalArgumentException("Classifier must not be null.");
        }
    }

    private static class DatasetPanel extends JPanel {
        private final LabeledPoint[] trainingData;
        private final LabeledPoint[] testData;
        private final double minX;
        private final double maxX;
        private final double minY;
        private final double maxY;
        private final Map<Integer, Color> classColors = new TreeMap<>();
        private final int[] predictedClasses;
        private final double accuracy;

        private DatasetPanel(
                LabeledPoint[] trainingData,
                LabeledPoint[] testData,
                KnnClassifier classifier
        ) {
            this.trainingData = trainingData;
            this.testData = testData;
            setBackground(Color.WHITE);

            this.predictedClasses = new int[testData.length];
            int correctPredictions = 0;
            for (int i = 0; i < testData.length; i++) {
                predictedClasses[i] = classifier.predict(testData[i].getPoint());
                if (predictedClasses[i] == testData[i].getClassId()) {
                    correctPredictions++;
                }
            }
            this.accuracy = (double) correctPredictions / testData.length;

            double smallestX = Double.POSITIVE_INFINITY;
            double largestX = Double.NEGATIVE_INFINITY;
            double smallestY = Double.POSITIVE_INFINITY;
            double largestY = Double.NEGATIVE_INFINITY;

            for (LabeledPoint labeledPoint : trainingData) {
                Point point = labeledPoint.getPoint();
                smallestX = Math.min(smallestX, point.getX());
                largestX = Math.max(largestX, point.getX());
                smallestY = Math.min(smallestY, point.getY());
                largestY = Math.max(largestY, point.getY());

                int classId = labeledPoint.getClassId();
                classColors.putIfAbsent(classId, getClassColor(classId));
            }

            for (LabeledPoint labeledPoint : testData) {
                Point point = labeledPoint.getPoint();
                smallestX = Math.min(smallestX, point.getX());
                largestX = Math.max(largestX, point.getX());
                smallestY = Math.min(smallestY, point.getY());
                largestY = Math.max(largestY, point.getY());
            }

            double xPadding = (largestX - smallestX) * 0.1 + 1;
            double yPadding = (largestY - smallestY) * 0.1 + 1;

            this.minX = smallestX - xPadding;
            this.maxX = largestX + xPadding;
            this.minY = smallestY - yPadding;
            this.maxY = largestY + yPadding;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            drawLegend(graphics2D);

            int plotTop = PADDING + LEGEND_HEIGHT;
            int plotWidth = getWidth() - 2 * PADDING;
            int plotHeight = getHeight() - plotTop - PADDING;

            graphics2D.setColor(Color.WHITE);
            graphics2D.fillRect(PADDING, plotTop, plotWidth, plotHeight);
            drawGrid(graphics2D, plotTop, plotWidth, plotHeight);

            graphics2D.setColor(new Color(190, 195, 202));
            graphics2D.drawRect(PADDING, plotTop, plotWidth, plotHeight);

            for (LabeledPoint labeledPoint : trainingData) {
                Point point = labeledPoint.getPoint();
                int x = toScreenX(point.getX(), plotWidth);
                int y = toScreenY(point.getY(), plotTop, plotHeight);

                Color classColor = classColors.get(labeledPoint.getClassId());
                graphics2D.setColor(new Color(
                        classColor.getRed(),
                        classColor.getGreen(),
                        classColor.getBlue(),
                        TRAINING_ALPHA
                ));
                graphics2D.fillOval(
                        x - TRAINING_POINT_SIZE / 2,
                        y - TRAINING_POINT_SIZE / 2,
                        TRAINING_POINT_SIZE,
                        TRAINING_POINT_SIZE
                );
            }

            graphics2D.setStroke(new BasicStroke(1.3f));
            for (int i = 0; i < testData.length; i++) {
                LabeledPoint testPoint = testData[i];
                Point point = testPoint.getPoint();
                int predictedClass = predictedClasses[i];
                int x = toScreenX(point.getX(), plotWidth);
                int y = toScreenY(point.getY(), plotTop, plotHeight);

                graphics2D.setColor(classColors.get(predictedClass));
                graphics2D.fillOval(
                        x - TEST_POINT_SIZE / 2,
                        y - TEST_POINT_SIZE / 2,
                        TEST_POINT_SIZE,
                        TEST_POINT_SIZE
                );

                graphics2D.setColor(Color.BLACK);
                graphics2D.drawOval(
                        x - TEST_POINT_SIZE / 2,
                        y - TEST_POINT_SIZE / 2,
                        TEST_POINT_SIZE,
                        TEST_POINT_SIZE
                );

                if (predictedClass != testPoint.getClassId()) {
                    graphics2D.setColor(new Color(35, 35, 35, 210));
                    graphics2D.drawLine(x - 4, y - 4, x + 4, y + 4);
                    graphics2D.drawLine(x - 4, y + 4, x + 4, y - 4);
                }
            }

            graphics2D.dispose();
        }

        private void drawLegend(Graphics2D graphics) {
            graphics.setFont(new Font("SansSerif", Font.PLAIN, 13));

            int y = 20;
            graphics.setColor(Color.BLACK);
            graphics.drawString("Training: small filled circle (true class)", PADDING, y);
            y += 20;

            graphics.setColor(Color.BLACK);
            graphics.drawOval(PADDING, y - 10, TEST_POINT_SIZE, TEST_POINT_SIZE);
            graphics.drawString("Test: outlined circle, color = predicted class", PADDING + 22, y);
            y += 20;

            graphics.setColor(Color.BLACK);
            graphics.drawLine(PADDING + 2, y - 8, PADDING + 10, y);
            graphics.drawLine(PADDING + 2, y, PADDING + 10, y - 8);
            graphics.drawString("X = incorrect prediction", PADDING + 22, y);

            graphics.drawString(
                    String.format("Test accuracy: %.1f%%", accuracy * 100),
                    PADDING + 250,
                    61
            );

            int legendX = getWidth() / 2;
            for (Map.Entry<Integer, Color> entry : classColors.entrySet()) {
                graphics.setColor(entry.getValue());
                graphics.fillOval(legendX, 12, TRAINING_POINT_SIZE, TRAINING_POINT_SIZE);
                graphics.setColor(Color.BLACK);
                graphics.drawString("Class " + entry.getKey(), legendX + 14, 21);
                legendX += 95;
            }
        }

        private void drawGrid(Graphics2D graphics, int plotTop, int plotWidth, int plotHeight) {
            graphics.setFont(new Font("SansSerif", Font.PLAIN, 11));

            for (int i = 0; i <= 5; i++) {
                int x = PADDING + i * plotWidth / 5;
                int y = plotTop + i * plotHeight / 5;
                graphics.setColor(new Color(232, 235, 239));
                graphics.drawLine(x, plotTop, x, plotTop + plotHeight);
                graphics.drawLine(PADDING, y, PADDING + plotWidth, y);

                double xValue = minX + i * (maxX - minX) / 5.0;
                double yValue = maxY - i * (maxY - minY) / 5.0;
                graphics.setColor(new Color(95, 100, 108));
                graphics.drawString(String.format("%.1f", xValue), x - 12, plotTop + plotHeight + 18);
                graphics.drawString(String.format("%.1f", yValue), PADDING - 42, y + 4);
            }
        }

        private int toScreenX(double x, int plotWidth) {
            return PADDING + (int) ((x - minX) / (maxX - minX) * plotWidth);
        }

        private int toScreenY(double y, int plotTop, int plotHeight) {
            return plotTop + plotHeight
                    - (int) ((y - minY) / (maxY - minY) * plotHeight);
        }

        private static Color getClassColor(int classId) {
            Color[] palette = {
                    new Color(220, 55, 55),
                    new Color(184, 196, 30),
                    new Color(35, 190, 90),
                    new Color(45, 145, 210),
                    new Color(150, 85, 190),
                    new Color(235, 135, 35)
            };
            return palette[Math.floorMod(classId, palette.length)];
        }
    }
}
