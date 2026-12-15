package org.example;

import java.io.IOException;
import java.nio.file.Path;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.nd4j.linalg.dataset.api.preprocessor.ImagePreProcessingScaler;
import org.nd4j.evaluation.classification.Evaluation;
import org.datavec.image.loader.NativeImageLoader;

public class App {
    private static final int BATCH_SIZE = 64;
    private static final int IMAGE_SIZE = 28;
    private static final int CLASSES = 10;

    private App() {}

    public static void main(String[] args) throws Exception {
        Path modelPath = Path.of("mnist-cnn.zip");
        if (args.length == 0) {
            train(3, modelPath);
        } else {
            System.out.println(predict(modelPath, Path.of(args[0])));
        }
    }
    private static MultiLayerNetwork createModel() {
        MultiLayerConfiguration configuration = new NeuralNetConfiguration.Builder()
                .seed(12345)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5).nIn(1).nOut(20)
                        .stride(1, 1).padding(2, 2).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5).nOut(50)
                        .stride(1, 1).padding(2, 2).activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(500).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(CLASSES).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(IMAGE_SIZE, IMAGE_SIZE, 1))
                .build();
        MultiLayerNetwork model = new MultiLayerNetwork(configuration);
        model.init();
        return model;
    }

    private static void train(int epochs, Path modelPath) throws IOException {
        MultiLayerNetwork model = createModel();
        for (int epoch = 0; epoch < epochs; epoch++) {
            DataSetIterator training = new MnistDataSetIterator(BATCH_SIZE, true, 12345);
            model.fit(training);
        }
        DataSetIterator testing = new MnistDataSetIterator(BATCH_SIZE, false, 12345);
        Evaluation evaluation = model.evaluate(testing);
        System.out.println("Test accuracy: " + evaluation.accuracy());
        ModelSerializer.writeModel(model, modelPath.toFile(), true);
    }

    private static int predict(Path modelPath, Path imagePath) throws IOException {
        MultiLayerNetwork model = ModelSerializer.restoreMultiLayerNetwork(modelPath.toFile());
        NativeImageLoader loader = new NativeImageLoader(IMAGE_SIZE, IMAGE_SIZE, 1);
        INDArray image = loader.asMatrix(imagePath.toFile());
        new ImagePreProcessingScaler(0, 1).transform(image);
        return model.predict(image.reshape(1, IMAGE_SIZE * IMAGE_SIZE))[0];
    }
}
