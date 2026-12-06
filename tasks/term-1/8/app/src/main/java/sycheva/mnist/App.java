package sycheva.mnist;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.linalg.learning.config.Adam;
import org.deeplearning4j.nn.conf.layers.ConvolutionLayer;
import org.nd4j.linalg.activations.Activation;
import org.deeplearning4j.nn.conf.layers.SubsamplingLayer;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.deeplearning4j.nn.conf.inputs.InputType;
import org.deeplearning4j.nn.conf.ConvolutionMode;
import org.deeplearning4j.datasets.iterator.impl.MnistDataSetIterator;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.deeplearning4j.optimize.listeners.ScoreIterationListener;
import org.nd4j.evaluation.classification.Evaluation;
import org.deeplearning4j.util.ModelSerializer;
import org.datavec.image.loader.NativeImageLoader;
import org.nd4j.linalg.api.ndarray.INDArray;
import java.io.File;
import java.io.IOException;

public class App {
    private static final int HEIGHT = 28;
    private static final int WIDTH = 28;
    private static final int CHANNELS = 1;
    private static final int NUM_CLASSES = 10;
    private static final int BATCH_SIZE = 64;
    private static final int EPOCHS = 3;
    private static final int SEED = 42;
    private static final double LEARNING_RATE = 0.001;
    private static final String MODEL_PATH = "model.zip";

    public static MultiLayerNetwork createModel(){
        MultiLayerConfiguration config = new NeuralNetConfiguration.Builder()
            .seed(SEED)
            .weightInit(WeightInit.XAVIER)
            .updater(new Adam(LEARNING_RATE))
            .convolutionMode(ConvolutionMode.Truncate)
            .list()
            .layer(new ConvolutionLayer.Builder(5, 5)
                .nIn(CHANNELS)
                .nOut(16)
                .stride(1, 1)
                .activation(Activation.RELU)
                .build())
            .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                .kernelSize(2, 2)
                .stride(2, 2)
                .build())
            .layer(new ConvolutionLayer.Builder(3, 3)
                .nOut(32)
                .stride(1, 1)
                .activation(Activation.RELU)
                .build())
            .layer(new SubsamplingLayer.Builder(SubsamplingLayer.PoolingType.MAX)
                .kernelSize(2, 2)
                .stride(2, 2)
                .build())
            .layer(new DenseLayer.Builder()
                .nOut(128) 
                .activation(Activation.RELU)
                .build())
            .layer(new OutputLayer.Builder(LossFunctions.LossFunction.NEGATIVELOGLIKELIHOOD)
                .nOut(NUM_CLASSES) 
                .activation(Activation.SOFTMAX)
                .build())
            .setInputType(InputType.convolutionalFlat(HEIGHT, WIDTH, CHANNELS))
            .build();
        
        MultiLayerNetwork model = new MultiLayerNetwork(config);
        model.init();
        return model;
    }

    public static void trainModel(MultiLayerNetwork model) throws IOException {
        DataSetIterator trainData = new MnistDataSetIterator(BATCH_SIZE, true, SEED);
        DataSetIterator testData = new MnistDataSetIterator(BATCH_SIZE, false, SEED);
        model.setListeners(new ScoreIterationListener(100));

        long startTime = System.nanoTime();
        for (int epoch = 0; epoch < EPOCHS; epoch++){
            System.out.printf("Epoch %d of %d%n", epoch + 1, EPOCHS);
            trainData.reset();
            model.fit(trainData);
        }
        long endTime = System.nanoTime();
        double result = (endTime - startTime)/1_000_000_000.0;
        System.out.printf("Training time: %.2f s%n", result);

        Evaluation evaluation = model.evaluate(testData);
        double accuracy = evaluation.accuracy() * 100;
        System.out.printf("Accuracy: %.2f%%%n", accuracy);
        System.out.println(evaluation.stats());
    }

    public static void saveModel(MultiLayerNetwork model) throws IOException {
        File file = new File(MODEL_PATH);
        ModelSerializer.writeModel(model, file, true);
        System.out.println(file.getAbsolutePath());
    }

    public static MultiLayerNetwork loadModel() throws IOException{
        File file = new File(MODEL_PATH);
        return ModelSerializer.restoreMultiLayerNetwork(file, true);
    }

    public static INDArray prepareImage(String imagePath)throws IOException {
        NativeImageLoader loader = new NativeImageLoader(HEIGHT, WIDTH, CHANNELS);
        File file = new File(imagePath);
        INDArray image = loader.asMatrix(file);
        image.divi(255.0);

        if (image.meanNumber().doubleValue() > 0.5){
            image.rsubi(1.0);
        }

        return image.reshape(1, HEIGHT * WIDTH);
    }

    public static int predict(MultiLayerNetwork model, String imagePath) throws IOException{
        INDArray image = prepareImage(imagePath);
        INDArray output = model.output(image);
        return output.argMax(1).getInt(0);
    }

    

    public static void main(String[] args) throws IOException {
        MultiLayerNetwork model;
        File file = new File(MODEL_PATH);

        if (file.exists()) {
            System.out.println("Loading saved model...");
            model = loadModel();
        } else {
            System.out.println("Training new model...");
            model = createModel();
            System.out.println(model.summary());
            trainModel(model);
            saveModel(model);
        }
        System.out.println("Model is ready!");

        if (args.length > 0) {
            String imagePath = args[0];
            int number = predict(model, imagePath);
            System.out.println("Number is " + number);
        } else {
            System.out.println("Please specify an image path.");
        }
    }

}
