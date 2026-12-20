package org.demakov;

import java.io.IOException;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DigitClassifierTest {
    @Test
    void savedNetworkPreservesPredictions(@TempDir Path directory) throws IOException {
        DigitClassifier classifier = DigitClassifier.create();
        float[] pixels = DigitImage.read(Path.of("../examples/7.png"));
        int prediction = classifier.predict(pixels);
        assertTrue(prediction >= 0 && prediction <= 9);

        Path model = directory.resolve("network.zip");
        classifier.save(model);
        assertEquals(prediction, DigitClassifier.load(model).predict(pixels));
    }
}
