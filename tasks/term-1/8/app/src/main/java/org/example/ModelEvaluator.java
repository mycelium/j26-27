
package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.eval.Evaluation;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;

import java.io.IOException;

public class ModelEvaluator {

    public static void evaluate(MultiLayerNetwork model)
            throws IOException {

        MnistDataSetIterator testIterator =
                new MnistDataSetIterator(128, false, 12345);

        Evaluation evaluation = model.evaluate(testIterator);

        System.out.println("Model accuracy: "
                + evaluation.accuracy() * 100 + "%");

        System.out.println(evaluation.stats());
    }
}
