
package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;

import java.io.IOException;

public class MNISTTrainer {

    public static void train(MultiLayerNetwork model, int epochs)
            throws IOException {

        int batchSize = 64;

        MnistDataSetIterator trainIterator =
                new MnistDataSetIterator(batchSize, true, 12345);

        for (int epoch = 0; epoch < epochs; epoch++) {

            System.out.println("Epoch " + (epoch + 1) + "/" + epochs);

            model.fit(trainIterator);

            trainIterator.reset();
        }

        System.out.println("Training completed.");
    }
}
