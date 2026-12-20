package org.example;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.api.ndarray.INDArray;

import java.io.File;

public class DigitRecognizer {

    public static void recognize(
            String modelPath, String imagePath)
            throws Exception {

        File modelFile = new File(modelPath);

        if (!modelFile.isFile()) {
            throw new IllegalArgumentException(
                    "Model not found. Train the model first.");
        }

        MultiLayerNetwork model =
                ModelSerializer.restoreMultiLayerNetwork(modelFile);

        INDArray input =
                ImageProcessor.preprocess(imagePath);

        INDArray output = model.output(input, false);

        int predictedDigit = output.argMax(1).getInt(0);

        System.out.println("Image: " + imagePath);

        System.out.println(
                "Predicted digit: " + predictedDigit);

        System.out.printf(
                "Confidence: %.2f%%%n",
                output.getDouble(0, predictedDigit) * 100);

        System.out.println("\nClass probabilities:");

        for (int digit = 0; digit < 10; digit++) {

            System.out.printf(
                    "%d: %.2f%%%n",
                    digit,
                    output.getDouble(0, digit) * 100);
        }
    }
}