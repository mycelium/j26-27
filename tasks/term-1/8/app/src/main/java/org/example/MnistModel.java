package org.example;

import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.conf.layers.PoolingType;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.evaluation.classification.Evaluation;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions.LossFunction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

final class MnistModel {
  static final Path FILE = Path.of("mnist-model.zip");
  private static final int BATCH_SIZE = 128;
  private static final int SEED = 42;

  private static MultiLayerNetwork create() {
    var configuration = new NeuralNetConfiguration.Builder()
            .seed(SEED)
            .weightInit(WeightInit.XAVIER)
            .updater(new Adam(0.001))
            .list()
            .layer(new ConvolutionLayer.Builder(5, 5).nOut(16).activation(Activation.RELU).build())
            .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
            .layer(new ConvolutionLayer.Builder(5, 5).nOut(32).activation(Activation.RELU).build())
            .layer(new SubsamplingLayer.Builder(PoolingType.MAX).kernelSize(2, 2).stride(2, 2).build())
            .layer(new DenseLayer.Builder().nOut(128).activation(Activation.RELU).build())
            .layer(new OutputLayer.Builder(LossFunction.MCXENT)
                    .nOut(10).activation(Activation.SOFTMAX).build())
            .setInputType(InputType.convolutionalFlat(DigitImage.SIZE, DigitImage.SIZE, 1))
            .build();
    var model = new MultiLayerNetwork(configuration);
    model.init();
    return model;
  }

  static void train(int epochs) throws IOException {
    var model = create();
    var training = MnistData.open(true, BATCH_SIZE, SEED);
    try {
      for (int epoch = 1; epoch <= epochs; epoch++) {
        System.out.printf("Эпоха %d из %d%n", epoch, epochs);
        long start = System.nanoTime();
        model.fit(training);
        double seconds = (System.nanoTime() - start) / 1e9;
        System.out.printf(Locale.ROOT, "Время обучения: %.1f с%n", seconds);
        reportAccuracy(model);
        training.reset();
      }
    } finally {
      training.close();
    }
    save(model);
    System.out.println("Модель сохранена в " + FILE);
  }

  static void evaluate() throws IOException {
    reportAccuracy(load());
  }

  private static void reportAccuracy(MultiLayerNetwork model) throws IOException {
    MnistDataSetIterator test = MnistData.open(false, BATCH_SIZE, SEED);
    try {
      Evaluation result = model.evaluate(test);
      int total = result.getNumRowCounter();
      System.out.printf(Locale.ROOT, "Точность: %.2f%% (%d из %d)%n",
              result.accuracy() * 100, Math.round(result.accuracy() * total), total);
    } finally {
      test.close();
    }
  }

  static int predict(float[] pixels) throws IOException {
    var model = load();
    try (var input = Nd4j.create(pixels, 1, pixels.length)) {
      return model.predict(input)[0];
    }
  }

  private static MultiLayerNetwork load() throws IOException {
    if (!Files.isRegularFile(FILE)) {
      throw new IOException("Модель не найдена, для обучения нужна команда train");
    }
    return MultiLayerNetwork.load(FILE.toFile(), false);
  }

  private static void save(MultiLayerNetwork model) throws IOException {
    Path temporary = Files.createTempFile(FILE.toAbsolutePath().getParent(), "mnist-", ".zip");
    try {
      model.save(temporary.toFile(), false);
      Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }
}
