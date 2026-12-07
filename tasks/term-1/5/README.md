# 5. Java: Sentiment Analysis with CoreNLP

## Файлы

- `app/src/main/java/org/example/App.java` — чтение отзывов и определение их тональности.
- `app/src/test/java/org/example/AppTest.java` — тест преобразования оценок CoreNLP в метки.
- `app/build.gradle.kts` — зависимости Stanford CoreNLP, модели и OpenCSV.

## Постановка задачи

Используя [датасет отзывов на фильмы IMDb](https://drive.google.com/file/d/15oxF9_ifxKMBs56eUIaziD4nRH3VUV9E)
Используя [Java-библиотеку Stanford CoreNLP](https://mvnrepository.com/artifact/edu.stanford.nlp/stanford-corenlp)
Разработать приложение, которое принимает набор отзывов на фильмы и для каждого из них проставляет оценку:

- `positive`
- `negative`
- `neutral`

## Датасет

Скачайте датасет по ссылке выше и поместите файл `IMDB Dataset.csv` в папку `data`:

```text
data/IMDB Dataset.csv
```

Папка `data` исключена из Git.

## Требования

- JDK 21
- Gradle Wrapper (`./gradlew`)

Если в свежем клоне отсутствует локальный JAR Gradle Wrapper, для его восстановления нужен установленный Gradle:

```bash
gradle wrapper
```

## Запуск

Из корневой папки лабораторной работы обработать первые 20 отзывов:

```bash
./gradlew run --args='"data/IMDB Dataset.csv" 20'
```

Пример результата для первых 20 отзывов:

```text
1: negative
2: positive
3: positive
4: negative
5: neutral
6: positive
7: negative
8: negative
9: neutral
10: positive
11: neutral
12: negative
13: negative
14: negative
15: neutral
16: negative
17: negative
18: negative
19: negative
20: neutral
```

Чтобы обработать весь датасет, не указывайте ограничение:

```bash
./gradlew run --args='"data/IMDB Dataset.csv"'
```

## Тесты

Запустить тесты:

```bash
./gradlew :app:test
```

Тест проверяет перевод числовой оценки CoreNLP в метки `positive`, `negative` и `neutral`.
