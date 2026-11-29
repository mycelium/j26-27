package org.example;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class App {

    static final String[] CLASSES = {"A", "B", "C"};
    static final int NUMBER_OF_NEIGHBORS = 5;

    static final int MIN_POINTS = 9;
    static final int MAX_POINTS = 30;

    static final double MIN_COORD = 0;
    static final double MAX_COORD = 100;


    record Point(double x, double y) {}

    record LabeledPoint(Point point, String label) {}

    record DistancePoint(double distance, String label) {}

    static List<LabeledPoint> generatePoints(Random rnd) {
        List<LabeledPoint> points = new ArrayList<>();
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "A"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "A"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "A"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "B"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "B"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "B"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "C"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "C"));
        points.add(new LabeledPoint(new Point(rnd.nextDouble() * MAX_COORD, rnd.nextDouble() * MAX_COORD), "C"));
        int border = rnd.nextInt(22);
        for (int i = 0; i < border; i++) {
            points.add(new LabeledPoint(new Point(rnd.nextDouble() * 100.0, rnd.nextDouble() * 100.0), CLASSES[rnd.nextInt(CLASSES.length)]));
        }
        return points;
    }

    static int indexOf(String[] array, String value) {
    for (int i = 0; i < array.length; i++) {
        if (array[i].equals(value)) {
            return i;
        }
    }
    return -1;
}

    /**
     * Классифицирует точку методом k ближайших соседей.
     *
     * @param data  известные точки с классами
     * @param query новая точка без класса
     * @param k     сколько ближайших соседей учитывать
     * @return название класса (одно из CLASSES)
     * @throws IllegalArgumentException если вход некорректен (по желанию):
     *         сообщение исключения будет показано пользователю в окне
     */
    static String classify(List<LabeledPoint> data, Point query, int num_neigh) {
    List<DistancePoint> neighbors = new ArrayList<>();
    double max_distance = 0;
    for (int i = 0; i < num_neigh; i++) {
        neighbors.add(new DistancePoint(
                Math.hypot(data.get(i).point().x() - query.x(), data.get(i).point().y() - query.y()),
                data.get(i).label()));
        if (neighbors.get(i).distance() > max_distance) {
            max_distance = neighbors.get(i).distance();
        }
    }

    for (int i = num_neigh; i < data.size(); i++) {
        double temp_distance = Math.hypot(data.get(i).point().x() - query.x(), data.get(i).point().y() - query.y());
        if (temp_distance < max_distance) {
            double temp_max_distance = 0;
            for (int j = 0; j < num_neigh; j++) {
                if (neighbors.get(j).distance() == max_distance) {
                    max_distance++; // чтобы при равных расстояниях замена не сработала дважды
                    neighbors.set(j, new DistancePoint(temp_distance, data.get(i).label()));
                }
                if (neighbors.get(j).distance() > temp_max_distance) {
                    temp_max_distance = neighbors.get(j).distance();
                }
            }
            max_distance = temp_max_distance;
        }
    }

    int[] label_counter = {0, 0, 0};
    double[] distance_counter = {0, 0, 0};
    int max_label_first = 0, max_label_second = 0;
    for (int i = 0; i < num_neigh; i++) {
        String label = neighbors.get(i).label();
        int idx = indexOf(CLASSES, label);
        label_counter[idx]++;
        distance_counter[idx] += neighbors.get(i).distance();
        if (label_counter[idx] == 2) {
            if (max_label_first == 0) {
                max_label_first = idx;
            } else {
                max_label_second = idx;
            }
        }
        if (label_counter[idx] == 3) {
            return label;
        }
    }
    if (distance_counter[max_label_first] < distance_counter[max_label_second]) {
        return CLASSES[max_label_first];
    } else {
        return CLASSES[max_label_second];
    }
}

    // public String getGreeting() {
    //     return "Hello World!";
    // }


    public static void main(String[] args) {
        // Всё, что связано с окном Swing, должно выполняться в особом потоке.
        SwingUtilities.invokeLater(App::showWindow);
    }

    // =====================================================================
    //  ГРАФИКА: окно, кнопки, диалог ввода
    // =====================================================================

    private static void showWindow() {
        Random rnd = new Random();

        PlotPanel plot = new PlotPanel();
        plot.setData(generatePoints(rnd));

        JButton regenerateButton = new JButton("Сгенерировать заново");
        JButton addPointButton = new JButton("Добавить точку");
        JButton exitButton = new JButton("Выход");

        JFrame frame = new JFrame("KNN: классификация точек");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        regenerateButton.addActionListener(e -> plot.setData(generatePoints(rnd)));
        addPointButton.addActionListener(e -> onAddPoint(frame, plot));
        exitButton.addActionListener(e -> System.exit(0));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        buttons.add(regenerateButton);
        buttons.add(addPointButton);
        buttons.add(exitButton);

        frame.setLayout(new BorderLayout());
        frame.add(plot, BorderLayout.CENTER);
        frame.add(buttons, BorderLayout.SOUTH);
        frame.pack();
        frame.setLocationRelativeTo(null);   // по центру экрана
        frame.setVisible(true);
    }

    /** Диалог ввода координат новой точки, классификация и добавление на график. */
    private static void onAddPoint(JFrame frame, PlotPanel plot) {
        JTextField xField = new JTextField(8);
        JTextField yField = new JTextField(8);

        JPanel fields = new JPanel(new GridLayout(2, 2, 8, 8));
        fields.add(new JLabel("X:"));
        fields.add(xField);
        fields.add(new JLabel("Y:"));
        fields.add(yField);

        String hint = "Допустимые значения: от " + (int) MIN_COORD + " до " + (int) MAX_COORD;
        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.add(new JLabel(hint), BorderLayout.NORTH);
        form.add(fields, BorderLayout.CENTER);

        // Спрашиваем, пока не введут корректные числа или не нажмут "Отмена".
        while (true) {
            int answer = JOptionPane.showConfirmDialog(frame, form, "Новая точка",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }

            double x;
            double y;
            try {
                x = Double.parseDouble(xField.getText().trim().replace(',', '.'));
                y = Double.parseDouble(yField.getText().trim().replace(',', '.'));
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Введите числа в оба поля.",
                        "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
                continue;
            }

            boolean xOk = x >= MIN_COORD && x <= MAX_COORD;
            boolean yOk = y >= MIN_COORD && y <= MAX_COORD;
            if (!xOk || !yOk) {
                JOptionPane.showMessageDialog(frame,
                        "Координаты должны быть в диапазоне от " + (int) MIN_COORD
                                + " до " + (int) MAX_COORD + ".",
                        "Ошибка ввода", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            Point query = new Point(x, y);
            String label;
            try {
                label = classify(plot.getData(), query, NUMBER_OF_NEIGHBORS);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(frame, ex.getMessage(),
                        "Не удалось классифицировать", JOptionPane.ERROR_MESSAGE);
                return;
            }

            plot.addNewPoint(new LabeledPoint(query, label));
            JOptionPane.showMessageDialog(frame,
                    "Точка (" + x + "; " + y + ") отнесена к классу «" + label + "»");
            return;
        }
    }

    static class PlotPanel extends JPanel {

        private static final Color[] COLORS = {
                new Color(220, 50, 47),    // класс 0 (A): красный
                new Color(38, 139, 210),   // класс 1 (B): синий
                new Color(46, 160, 67)     // класс 2 (C): зелёный
        };
        private static final double TICK_STEP = 10;
        private static final File IMAGE_FILE = new File("plot.png");

        private List<LabeledPoint> data = new ArrayList<>();
        private final List<LabeledPoint> newPoints = new ArrayList<>();

        // Геометрия области графика в пикселях: пересчитывается при каждой отрисовке.
        private int left;
        private int top;
        private int plotW;
        private int plotH;

        PlotPanel() {
            setPreferredSize(new Dimension(720, 540));
            setBackground(Color.WHITE);
        }

        List<LabeledPoint> getData() {
            return data;
        }

        /** Заменяет набор точек (добавленные пользователем точки очищаются). */
        void setData(List<LabeledPoint> newData) {
            this.data = newData;
            newPoints.clear();
            refresh();
        }

        /** Добавляет на график классифицированную пользовательскую точку. */
        void addNewPoint(LabeledPoint p) {
            newPoints.add(p);
            refresh();
        }

        /** Перерисовывает панель и сохраняет текущий график в файл plot.png. */
        private void refresh() {
            repaint();
            saveImage(IMAGE_FILE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            drawPlot((Graphics2D) g, getWidth(), getHeight());
        }

        /** Рисует график в файл (тот же код, что и на экране). */
        void saveImage(File file) {
            int width = 800;
            int height = 600;
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            drawPlot(g, width, height);
            g.dispose();
            try {
                ImageIO.write(image, "png", file);
            } catch (IOException e) {
                System.err.println("Не удалось сохранить изображение: " + e.getMessage());
            }
        }

        // ---------------- отрисовка ----------------

        private void drawPlot(Graphics2D g, int width, int height) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // фон
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);

            // отступы вокруг области графика (место под подписи)
            left = 60;
            top = 40;
            plotW = width - left - 40;
            plotH = height - top - 55;

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            FontMetrics fm = g.getFontMetrics();

            // сетка, засечки и числа на осях
            for (double v = MIN_COORD; v <= MAX_COORD; v += TICK_STEP) {
                String text = String.valueOf((int) v);

                int px = pixelX(v);
                g.setColor(new Color(225, 225, 225));
                g.drawLine(px, top, px, top + plotH);
                g.setColor(Color.DARK_GRAY);
                g.drawLine(px, top + plotH, px, top + plotH + 4);
                g.drawString(text, px - fm.stringWidth(text) / 2, top + plotH + 8 + fm.getAscent());

                int py = pixelY(v);
                g.setColor(new Color(225, 225, 225));
                g.drawLine(left, py, left + plotW, py);
                g.setColor(Color.DARK_GRAY);
                g.drawLine(left - 4, py, left, py);
                g.drawString(text, left - 8 - fm.stringWidth(text), py + fm.getAscent() / 2 - 1);
            }

            // оси
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(left, top + plotH, left + plotW, top + plotH);   // ось X
            g.drawLine(left, top, left, top + plotH);                   // ось Y
            g.setStroke(new BasicStroke(1f));

            // названия осей
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            FontMetrics bold = g.getFontMetrics();
            g.drawString("X", left + plotW + 12, top + plotH + bold.getAscent() / 2 - 1);
            g.drawString("Y", left - bold.stringWidth("Y") / 2, top - 14);

            // точки набора и новые точки
            for (LabeledPoint p : data) {
                drawDot(g, p, 10, false);
            }
            for (LabeledPoint p : newPoints) {
                drawDot(g, p, 14, true);
            }
        }

        /** Кружок точки: заливка цветом класса, у новых точек толстая чёрная обводка. */
        private void drawDot(Graphics2D g, LabeledPoint p, int diameter, boolean isNew) {
            int cx = pixelX(p.point().x());
            int cy = pixelY(p.point().y());
            int x0 = cx - diameter / 2;
            int y0 = cy - diameter / 2;

            g.setColor(colorOf(p.label()));
            g.fillOval(x0, y0, diameter, diameter);

            g.setColor(isNew ? Color.BLACK : new Color(60, 60, 60));
            g.setStroke(new BasicStroke(isNew ? 2.5f : 1f));
            g.drawOval(x0, y0, diameter, diameter);
            g.setStroke(new BasicStroke(1f));
        }

        private Color colorOf(String label) {
            for (int i = 0; i < CLASSES.length; i++) {
                if (CLASSES[i].equals(label)) {
                    return COLORS[i];
                }
            }
            return Color.GRAY;   // неизвестный класс
        }

        // Перевод координат данных в пиксели. Ось Y в пикселях направлена вниз,
        // поэтому для Y результат "переворачивается".
        private int pixelX(double x) {
            return left + (int) Math.round((x - MIN_COORD) / (MAX_COORD - MIN_COORD) * plotW);
        }

        private int pixelY(double y) {
            return top + plotH - (int) Math.round((y - MIN_COORD) / (MAX_COORD - MIN_COORD) * plotH);
        }
    }
}
