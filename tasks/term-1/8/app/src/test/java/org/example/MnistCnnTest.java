package org.example;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.junit.jupiter.api.Test;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import static org.junit.jupiter.api.Assertions.*;

class MnistCnnTest {

    @Test
    void forwardPassGivesProbabilityDistributionOverTenClasses() {
        MultiLayerNetwork net = MnistCnn.build(1);
        INDArray out = net.output(Nd4j.rand(3, 28 * 28));
        assertArrayEquals(new long[]{3, 10}, out.shape());
        for (int i = 0; i < 3; i++) {
            assertEquals(1.0, out.getRow(i).sumNumber().doubleValue(), 1e-4);
        }
    }
}
