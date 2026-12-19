package org.example;

import org.datavec.image.loader.NativeImageLoader;
import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.dataset.api.preprocessor.ImagePreProcessingScaler;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import java.io.File;

public class App {

    private static final String MODEL_PATH = "mnist-cnn.zip";
    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 3;
    private static final int SEED = 123;

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            trainAndEvaluate();
        } else {
            predict(args[0]);
        }
    }

    /** Обучение сети на MNIST и измерение точности на тестовой выборке. */
    private static void trainAndEvaluate() throws Exception {
        DataSetIterator trainIter = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        DataSetIterator testIter = new MnistDataSetIterator(BATCH_SIZE, false, SEED);

        MultiLayerConfiguration conf = new NeuralNetConfiguration.Builder()
                .seed(SEED)
                .updater(new Adam(1e-3))
                .weightInit(WeightInit.XAVIER)
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(1).nOut(20).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nOut(50).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder()
                        .nOut(500).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(28, 28, 1))
                .build();

        MultiLayerNetwork net = new MultiLayerNetwork(conf);
        net.init();
        net.setListeners(new ScoreIterationListener(100));

        for (int epoch = 1; epoch <= EPOCHS; epoch++) {
            net.fit(trainIter);
            System.out.println("Эпоха " + epoch + " завершена");
        }

        Evaluation eval = net.evaluate(testIter);
        System.out.println(eval.stats());
        System.out.printf("Точность на тестовой выборке: %.4f%n", eval.accuracy());

        ModelSerializer.writeModel(net, MODEL_PATH, true);
        System.out.println("Модель сохранена в " + MODEL_PATH);
    }

    /** Вход: файл с изображением цифры. Выход: распознанная цифра. */
    private static void predict(String imagePath) throws Exception {
        MultiLayerNetwork net = ModelSerializer.restoreMultiLayerNetwork(new File(MODEL_PATH));

        NativeImageLoader loader = new NativeImageLoader(28, 28, 1);
        INDArray image = loader.asMatrix(new File(imagePath));
        new ImagePreProcessingScaler(0, 1).transform(image);

        int digit = net.output(image.reshape(1, 28 * 28)).argMax(1).getInt(0);
        System.out.println("Распознана цифра: " + digit);
    }
}