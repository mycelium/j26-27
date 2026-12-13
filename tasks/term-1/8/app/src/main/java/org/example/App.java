package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.util.Locale;

public class App {
    static final File MODEL_FILE = new File("model.zip");

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            train(2);
        } else if (args[0].equals("train") && args.length <= 2) {
            int epochs = 2;
            if (args.length == 2) {
                try {
                    epochs = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    System.out.println("Количество эпох должно быть целым числом.");
                    return;
                }
            }
            if (epochs < 1) {
                System.out.println("Количество эпох должно быть больше нуля.");
                return;
            }
            train(epochs);
        } else if (args[0].equals("predict") && args.length == 2) {
            predict(args[1]);
        } else {
            System.out.println("Используйте train [эпохи] или predict <файл изображения>.");
        }
    }

    public static MultiLayerNetwork createModel() {
        MultiLayerConfiguration config = new NeuralNetConfiguration.Builder()
                .seed(123)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(0.001))
                .list()
                .layer(new ConvolutionLayer.Builder(5, 5)
                        .nIn(1).nOut(8).stride(1, 1)
                        .activation(Activation.RELU).build())
                .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                        .kernelSize(2, 2).stride(2, 2).build())
                .layer(new DenseLayer.Builder().nOut(32)
                        .activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MCXENT)
                        .nOut(10).activation(Activation.SOFTMAX).build())
                .setInputType(InputType.convolutionalFlat(28, 28, 1))
                .build();

        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    public static void train(int epochs) throws IOException {
        System.out.println("Загрузка датасета MNIST...");
        File directory = new File("mnist");
        MnistFiles.prepare(directory);

        int batchSize = 64;
        MnistDataSetIterator train = new MnistDataSetIterator(
                batchSize, 60000, false, true, true, 123, directory);
        MnistDataSetIterator test = new MnistDataSetIterator(
                batchSize, 10000, false, false, false, 123, directory);
        MultiLayerNetwork model = createModel();

        for (int epoch = 1; epoch <= epochs; epoch++) {
            train.reset();
            System.out.println("Эпоха " + epoch + " из " + epochs);
            int batch = 0;
            while (train.hasNext()) {
                model.fit(train.next());
                batch++;
                if (batch % 100 == 0) {
                    System.out.println("Обработано пакетов: " + batch + " из 938");
                }
            }
        }

        test.reset();
        Evaluation evaluation = model.evaluate(test);
        System.out.printf(Locale.US, "Точность модели: %.2f%%%n", evaluation.accuracy() * 100);
        System.out.println(evaluation.stats());

        model.save(MODEL_FILE);
        System.out.println("Модель сохранена в model.zip");

        test.reset();
        DataSet example = test.next();
        float[] pixels = new float[784];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = example.getFeatures().getFloat(0, i);
        }
        DigitImage.save(pixels, new File("sample.png"));
        int label = Nd4j.argMax(example.getLabels(), 1).getInt(0);
        System.out.println("Пример сохранён в sample.png. Правильная цифра: " + label);
        train.close();
        test.close();
    }

    public static void predict(String path) throws IOException {
        if (!MODEL_FILE.isFile()) {
            System.out.println("Модель не найдена. Сначала запустите train.");
            return;
        }
        File file = new File(path);
        if (!file.isFile()) {
            System.out.println("Изображение не найдено: " + path);
            return;
        }
        BufferedImage image = ImageIO.read(file);
        if (image == null) {
            System.out.println("Не удалось прочитать изображение.");
            return;
        }

        float[] pixels = DigitImage.toPixels(image);
        INDArray input = Nd4j.create(pixels).reshape(1, 784);
        MultiLayerNetwork model = MultiLayerNetwork.load(MODEL_FILE, false);
        INDArray output = model.output(input, false);
        int digit = Nd4j.argMax(output, 1).getInt(0);

        System.out.println("Распознанная цифра: " + digit);
        System.out.printf(Locale.US, "Оценка модели: %.2f%%%n", output.getDouble(0, digit) * 100);
    }
}
