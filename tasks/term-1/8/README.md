# Lab 8: Image classification with DeepLearning4j

Group: 40102
Name: Ovi Md Shamin Yasir

## Task

- Make and train a convolutional neural network (CNN)
- Use the library DeepLearning4j (DL4J)
- Use the MNIST dataset
- Measure the accuracy of the model
- Input: an image with a digit
- Output: the digit

## Files

- `app/src/main/java/org/example/App.java` - the program
- `app/src/test/java/org/example/AppTest.java` - tests for turning a picture into the network input
- `app/build.gradle.kts` - I added DL4J (`deeplearning4j-core`) and ND4J (`nd4j-native-platform`, the math part with native code), version 1.0.0-M2.1
- `app/samples/` - 10 images from the MNIST test set, saved by the program, to try the input

## MNIST

70000 black and white images of handwritten digits 0-9, every image is 28 x 28 pixels. 60000 are for training and 10000 for testing. DL4J has `MnistDataSetIterator`, it downloads the dataset the first time and gives the images in batches.

## The network

| Layer | What it does | Output |
|---|---|---|
| input | 28 x 28 image, 1 color | 28 x 28 x 1 |
| convolution 5x5, 20 filters, ReLU | finds small patterns (lines, corners) | 24 x 24 x 20 |
| max pooling 2x2 | makes the image 2 times smaller, keeps the strongest values | 12 x 12 x 20 |
| convolution 5x5, 50 filters, ReLU | finds bigger patterns from the small ones | 8 x 8 x 50 |
| max pooling 2x2 | 2 times smaller again | 4 x 4 x 50 |
| dense, 500 neurons, ReLU | joins all patterns together | 500 |
| output, 10 neurons, softmax | probability of every digit 0-9 | 10 |

Training: optimizer Adam (learning rate 0.001), batch of 64 images, 2 epochs (2 times over all 60000 training images), loss: negative log likelihood.

## How it works

1. If there is no `model.zip`, the program trains the network. After every epoch it prints the accuracy on the 10000 test images, and at the end the full statistics. Then it saves the model to `model.zip` and 10 test images to `samples/`.
2. If `model.zip` already exists, the program loads it and does not train again (to train again, delete `model.zip`).
3. For every image in the arguments it prints the digit:
   - the image is made 28 x 28 and gray, and the pixels are changed to numbers from 0 to 1
   - MNIST has a white digit on black. If the image is mostly white (a black digit on white paper), it is inverted
   - the network gives 10 probabilities, the digit with the biggest one is the answer

## How to run

In the folder `tasks/term-1/8` (with Gradle 8.14.3, `gradlew` does not work because the repo has no `.jar` files):

```
gradle run
gradle run --args="samples/test0_digit6.png samples/test2_digit3.png"
gradle test
```

The first `gradle run` trains the network. The first build downloads DL4J (it is big, more than 1 GB, because `nd4j-native-platform` has the native code for all systems) and MNIST.

## Results

My computer: AMD Ryzen 7 5800H (8 cores, 16 threads), 16 GB RAM, Windows. Training is on the CPU.

```
Epoch 1: accuracy on test images = 98.18% (47 s)
Epoch 2: accuracy on test images = 99.09% (49 s)

 Accuracy:        0.9909
 Precision:       0.9910
 Recall:          0.9907
 F1 Score:        0.9908
```

**Accuracy on the 10000 test images: 99.09%** (9909 right, 91 wrong).

The confusion matrix (row = real digit, column = what the network said):

```
    0    1    2    3    4    5    6    7    8    9
  979    0    0    0    0    0    0    1    0    0 | 0
    0 1132    1    0    0    0    0    2    0    0 | 1
    2    1 1028    0    0    0    0    1    0    0 | 2
    1    0    1 1002    0    2    0    2    1    1 | 3
    0    0    0    0  980    0    0    0    0    2 | 4
    2    0    0    6    0  877    2    1    1    3 | 5
    9    2    0    0    2    1  944    0    0    0 | 6
    0    3    7    0    0    0    0 1015    0    3 | 7
    3    1    4    0    0    0    0    2  956    8 | 8
    1    0    0    1    4    2    0    5    0  996 | 9
```

The most common mistakes: 6 -> 0 (9 times), 8 -> 9 (8 times), 7 -> 2 (7 times), 5 -> 3 (6 times). These digits look alike when they are written badly.

Input and output on images from `samples/`:

```
samples/test0_digit6.png -> digit 6
samples/test2_digit3.png -> digit 3
samples/test6_digit7.png -> digit 7
```

- After 1 epoch the accuracy is already 98.18%, the second epoch gives 99.09%. More epochs would add only a little.
- One epoch takes about 48 seconds on my CPU.
