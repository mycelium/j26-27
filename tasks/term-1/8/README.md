# MNIST + DeepLearning4j (CNN)

Свёрточная сеть (LeNet-подобная) на DL4J: обучение на MNIST, оценка точности, распознавание цифры по изображению.

## Команды (из корня проекта)

```
gradle :app:run --args="train"            # обучение (5 эпох), вывод accuracy, сохранение models/mnist-cnn.zip
gradle :app:run --args="train 10 128"     # 10 эпох, batch 128
gradle :app:run --args="samples 10"       # выгрузить 10 тестовых картинок в samples/
gradle :app:run --args="predict samples/sample_00_label_7.png"
gradle :app:test                          # тесты (без скачивания MNIST)
```

Рабочая директория `run` — папка `app/`, поэтому модель и samples создаются в `app/models` и `app/samples`.

## Структура

- `MnistCnn` — архитектура сети
- `Trainer` — обучение, оценка (accuracy, confusion matrix), сохранение модели и `metrics.txt`
- `DigitPreprocessor` — картинка любого размера -> 28x28 в формате MNIST (инверсия, кроп, центрирование)
- `DigitClassifier` — загрузка модели и `predict(изображение) -> цифра`
- `App` — командная строка
