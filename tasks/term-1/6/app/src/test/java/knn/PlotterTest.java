package knn;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class PlotterTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void savesAReadablePng() throws Exception {
        LabeledPoint[] training = {
                new LabeledPoint(new Point(-1, -1), 0),
                new LabeledPoint(new Point(1, 1), 1),
                new LabeledPoint(new Point(0, 2), 2)
        };
        KnnClassifier classifier = new KnnClassifier(training, 1, DistanceMetric.L2);
        File output = new File(temporaryFolder.getRoot(), "plot.png");

        Plotter.saveResults(training, training, classifier, output.toPath());

        BufferedImage image = ImageIO.read(output);
        assertNotNull(image);
        assertEquals(900, image.getWidth());
        assertEquals(800, image.getHeight());
    }
}
