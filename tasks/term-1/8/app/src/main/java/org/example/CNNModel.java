
package org.example;

import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

public class CNNModel {

    public static MultiLayerNetwork createModel() {

        MultiLayerConfiguration configuration =
                new NeuralNetConfiguration.Builder()
                        .seed(123)
                        .weightInit(WeightInit.XAVIER)
                        .updater(new Adam(0.001))
                        .l2(0.0005)
                        .list()

                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nIn(1)
                                .nOut(20)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())

                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())

                        .layer(new ConvolutionLayer.Builder(5, 5)
                                .nOut(50)
                                .stride(1, 1)
                                .activation(Activation.RELU)
                                .build())

                        .layer(new SubsamplingLayer.Builder(
                                SubsamplingLayer.PoolingType.MAX)
                                .kernelSize(2, 2)
                                .stride(2, 2)
                                .build())

                        .layer(new DenseLayer.Builder()
                                .nOut(500)
                                .activation(Activation.RELU)
                                .build())

                        .layer(new OutputLayer.Builder(
                                LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                                .nOut(10)
                                .activation(Activation.SOFTMAX)
                                .build())

                        .setInputType(InputType.convolutionalFlat(28, 28, 1))
                        .build();

        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();

        return model;
    }
}
