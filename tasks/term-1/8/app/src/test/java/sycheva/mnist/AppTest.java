package sycheva.mnist;

import org.junit.jupiter.api.Test;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void testModelCreation() {
        MultiLayerNetwork model = App.createModel();

        assertNotNull(model);
    }

    @Test
    void testLayerCount() {
        MultiLayerNetwork model = App.createModel();

        assertEquals(6, model.getnLayers());
    }

    @Test
    void testParameterCount() {
        MultiLayerNetwork model = App.createModel();

        assertEquals(108874L, model.numParams());
    }

    @Test
    void testOutputShape() {
        MultiLayerNetwork model = App.createModel();

        INDArray input = Nd4j.zeros(1, 784);
        INDArray output = model.output(input);

        assertArrayEquals(new long[]{1, 10}, output.shape());
    }

    @Test
    void testOutputProbabilities() {
        MultiLayerNetwork model = App.createModel();

        INDArray input = Nd4j.rand(1, 784);
        INDArray output = model.output(input);

        double sum = output.sumNumber().doubleValue();

        assertEquals(1.0, sum, 0.0001);
        assertTrue(output.minNumber().doubleValue() >= 0);
        assertTrue(output.maxNumber().doubleValue() <= 1);
    }

    @Test
    void testPredictionRange() {
        MultiLayerNetwork model = App.createModel();

        INDArray input = Nd4j.rand(1, 784);
        INDArray output = model.output(input);

        int number = output.argMax(1).getInt(0);

        assertTrue(number >= 0 && number <= 9);
    }
}
