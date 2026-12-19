package org.example;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppTest {
    @Test
    void recognizesSeven() throws IOException {
        MultiLayerNetwork model = App.loadModel();
        var input = DigitImage.read(new File("data/example.png"));
        assertEquals(7, model.output(input, false).argMax(1).getInt(0));
    }

    @Test
    void readsLastTestBatch() throws IOException {
        Mnist test = new Mnist("t10k");
        assertEquals(10000, test.size());
        assertEquals(16, test.batch(9984, 128).numExamples());
    }
}
