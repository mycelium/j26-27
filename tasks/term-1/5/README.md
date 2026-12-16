# 5. Java: Sentiment Analysis with CoreNLP

## Постановка задачи:
* Используя датасет: https://drive.google.com/file/d/15oxF9_ifxKMBs56eUIaziD4nRH3VUV9E
* Используя Java библиотеку: https://mvnrepository.com/artifact/edu.stanford.nlp/stanford-corenlp
* Разработать приложение, которое принимает набор отзывов на фильмы и для каждого из них проставляет оценку:
    * positive
    * negative
    * neutral




## Функции.

`analyze(String review)` -- очищает текст отзыва от HTML-тегов `<br>` и лишних пробелов, разбивает его на предложения с помощью Stanford CoreNLP и вычисляет взвешенную оценку тональности пропорционально количеству слов в каждом предложении.

`classify(double avg)` -- переводит среднюю числовую оценку предложения (`0..4`) в одну из трех итоговых категорий: `negative` (`<= 1.5`), `positive` (`>= 2.5`) или `neutral`.

`main(String[] args)` -- точка входа. Считывает параметры командной строки (путь к CSV-файлу, необязательный лимит строк и путь к выходному файлу), построчно обрабатывает датасет через `CSVReader`, выводит реальную и предсказанную оценки в консоль, сохраняет результаты в CSV и вычисляет итоговую точность (`Accuracy`).


Если не уточнено количество строк, то беруться все строки, если не уточнен файл выхода, то записи не происходит.

## Запуск программы.

Команда для запуска имеет такую структуру:
```
./gradlew run -q --console=plain --args="[путь] [количество строк] [выходной файл]"

```

Примеры запуска:
```
./gradlew run -q --console=plain --args="'/mnt/d/sem3/python/java_labs/5/IMDB Dataset.csv' 5"
SLF4J: Failed to load class "org.slf4j.impl.StaticLoggerBinder".
SLF4J: Defaulting to no-operation (NOP) logger implementation
SLF4J: See http://www.slf4j.org/codes.html#StaticLoggerBinder for further details.
1: real = positive, predicted = negative
2: real = positive, predicted = positive
3: real = positive, predicted = positive
4: real = negative, predicted = neutral
5: real = positive, predicted = neutral

Total: 5, Correct: 2, Accuracy: 40.00%
```

# Тесты

* `testClassify()` — корректность перевода числовой оценки (от `0` до `4`) в категории `negative` (`<= 1.5`), `neutral` (`1.5–2.5`) и `positive` (`>= 2.5`), включая граничные значения.
* `testAnalyze()` — полный цикл анализа через Stanford CoreNLP: определение позитивного и негативного отзывов, а также возврат `neutral` для пустой строки и `null`.

## Запуск

```bash
./gradlew test
```
