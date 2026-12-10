# Lab 6: K-nearest neighbors

The app generates four Gaussian clusters, trains a KNN classifier, measures its accuracy on a separate generated set, and writes a plot to `artifacts/knn-results.png`. Training points use their known classes; test points use predicted classes, and incorrect predictions are marked with a cross.

Run `gradle :app:test` to test the distance metrics, classifier, dataset generator, and PNG output. Run `gradle :app:run` to generate the example. Add `--args="--show"` to open the plot window, or `--args="--plot path/to/file.png"` to choose another output path.
