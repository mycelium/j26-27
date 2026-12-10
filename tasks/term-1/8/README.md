# Lab 8: MNIST CNN

This app trains a convolutional network with DL4J on MNIST, reports accuracy on a held-out part of the test set, and saves the model to `artifacts/mnist-cnn.zip`. The defaults train for two epochs on 10,000 images and evaluate on 2,000. Increase `--train-limit`, `--test-limit`, and `--epochs` for a longer run.

Run `gradle :app:test`, then `gradle :app:run`. To classify your own image, pass `--image path/to/digit.png`. The loader scales it into a centered 28 x 28 grayscale image and handles either a light or dark background. To reuse a saved model without training, run `gradle :app:run --args="--predict-only --model artifacts/mnist-cnn.zip --image path/to/digit.png"`.
