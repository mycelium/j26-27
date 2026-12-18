package org.example;

import java.util.*;


public class KnnClassifier {
    
    private final List<Point> points;

    public KnnClassifier(List<Point> points){
        this.points = List.copyOf(points);
    }

    public String classify(double x, double y, int k) {

        if (k < 1 || k > points.size()) {
            throw new IllegalArgumentException("k должно быть от 1 до " + points.size());
        }

        List<Point> neighbours = points.stream()
            .sorted(Comparator.comparingDouble((Point p) -> p.distanceTo(x, y)))
            .limit(k)
            .toList();
        
        Map<String, Integer> votes = new HashMap<>();

        for(Point p: neighbours){
            votes.merge(p.label(), 1, Integer::sum);
        }

        int best = Collections.max(votes.values());
        
        for(Point p: neighbours){
            if (votes.get(p.label()) == best){
                return p.label();
            }
        }

        throw new IllegalStateException("нет соседей");

    }

    public static void main() {

    }

}

