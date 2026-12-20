package org.demakov;

import java.io.IOException;
import javax.imageio.ImageIO;

import org.demakov.classification.KnnClassifier;
import org.demakov.model.Point;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

public class AppTest {
    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void predictsAllThreeDemoClasses() {
        var classifier = new KnnClassifier(App.demoDataset(), 3);
        assertEquals("A", classifier.predict(new Point(3, 2)));
        assertEquals("B", classifier.predict(new Point(7, 2)));
        assertEquals("C", classifier.predict(new Point(4, 8)));
    }

    @Test
    public void writesPngWithThreeColorsAndQuery() throws IOException {
        var file = temp.newFile("points.png");
        App.run(new String[]{"3", "2", "3"}, file.toPath());
        var image = ImageIO.read(file);
        assertNotNull(image);
        int classA = image.getRGB(144, 576);
        int classB = image.getRGB(468, 576);
        int classC = image.getRGB(306, 252);
        assertNotEquals(classA, classB);
        assertNotEquals(classA, classC);
        assertNotEquals(classB, classC);
        assertEquals(classA, image.getRGB(252, 522));
    }

    @Test
    public void rejectsInvalidCoordinates() {
        for (String invalid : new String[]{"NaN", "Infinity", "abc"}) {
            assertThrows(IllegalArgumentException.class, () -> App.readQuery(new String[]{invalid, "2"}));
        }
    }

    @Test
    public void readsQueryCoordinates() {
        Point query = App.readQuery(new String[]{"-1.5", "2.25"});

        assertEquals(-1.5, query.x(), 0.0);
        assertEquals(2.25, query.y(), 0.0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMissingCoordinate() {
        App.readQuery(new String[]{"2.25"});
    }
}
