# 8. Java: Image Classification with DeepLearning4j (DL4J)

**Файлы:**
- `app/src/main/java/org/example/App.java` — CNN + обучение + оценка точности
- `app/build.gradle.kts` — зависимости DeepLearning4j
- `README.md` — описание решения

## Постановка задачи
- Реализовать и обучить свёрточную нейронную сеть (CNN)
- Использовать библиотеку DeepLearning4j
- Использовать датасет MNIST
- Измерить точность модели
- Вход: изображение с цифрой → Выход: значение цифры (0–9)

## Архитектура сети
1. Convolution 5×5 (20 фильтров) + ReLU  
2. MaxPooling 2×2  
3. Convolution 5×5 (50 фильтров) + ReLU  
4. MaxPooling 2×2  
5. Dense 500 + ReLU  
6. Output 10 + Softmax  

## Детали реализации
- Датасет MNIST загружается через `MnistDataSetIterator`
- Оптимизатор: Adam (learning rate = 0.001)
- Количество эпох: 3
- Batch size: 64
- Используется CPU-бэкенд ND4J

## Запуск
```bash
./gradlew run
```

## Результаты
После 3 эпох обучения на тестовой выборке MNIST:

| Метрика     | Значение |
|-------------|----------|
| Accuracy    | 0.9882   |
| Precision   | 0.9880   |
| Recall      | 0.9881   |
| F1 Score    | 0.9880   |

Пример предсказания одной цифры из тестовой выборки отработал корректно (предсказанная и настоящая метка совпали).
