package org.example;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Классификатор k-ближайших соседей (KNN).
 * Не использует никаких специализированных ML-библиотек.
 */
public class KNNClassifier {

    private final List<Point> trainingSet;
    private final int k;

    public KNNClassifier(List<Point> trainingSet, int k) {
        if (trainingSet == null || trainingSet.isEmpty()) {
            throw new IllegalArgumentException("Training set must not be empty");
        }
        if (k < 1) {
            throw new IllegalArgumentException("k must be >= 1");
        }
        this.trainingSet = new ArrayList<>(trainingSet);
        this.k = k;
    }

    /**
     * Классифицирует новую точку.
     * @param point точка без метки класса
     * @return предсказанный класс
     */
    public String classify(Point point) {
        // Считаем расстояние до всех точек обучающей выборки
        List<Neighbor> neighbors = trainingSet.stream()
                .map(p -> new Neighbor(p, point.distanceTo(p)))
                .sorted(Comparator.comparingDouble(Neighbor::distance))
                .limit(k)
                .collect(Collectors.toList());

        // Голосование большинством
        Map<String, Long> votes = neighbors.stream()
                .collect(Collectors.groupingBy(
                        n -> n.point().getLabel(),
                        Collectors.counting()
                ));

        return votes.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElseThrow(() -> new IllegalStateException("No votes"));
    }

    /**
     * Возвращает k ближайших соседей (для отладки/визуализации).
     */
    public List<Point> getNearestNeighbors(Point point) {
        return trainingSet.stream()
                .map(p -> new Neighbor(p, point.distanceTo(p)))
                .sorted(Comparator.comparingDouble(Neighbor::distance))
                .limit(k)
                .map(Neighbor::point)
                .collect(Collectors.toList());
    }

    private record Neighbor(Point point, double distance) {}
}
