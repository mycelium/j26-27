package org.demakov.classification;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import org.demakov.model.LabeledPoint;
import org.demakov.model.Point;

public class KnnClassifier {
    private record Neighbor(String label, double distance) implements Comparable<Neighbor> {
        @Override
        public int compareTo(Neighbor other) {
            int compareDistance = Double.compare(distance(), other.distance());
            if (compareDistance == 0) {
                return label().compareTo(other.label());
            }
            return compareDistance;
        }
    }

    private static class NeighborQueue implements Iterable<Neighbor> {
        private final PriorityQueue<Neighbor> queue;
        private final int maxSize;

        public NeighborQueue(int maxSize) {
            this.maxSize = maxSize;
            queue = new PriorityQueue<>(this.maxSize, Collections.reverseOrder());
        }

        public void offer(Neighbor neighbor) {
            if (queue.size() == maxSize) {
                Neighbor head = queue.peek();
                if (neighbor.compareTo(head) < 0) {
                    queue.poll();
                } else {
                    return;
                }
            }

            queue.offer(neighbor);
        }

        @Override
        public Iterator<Neighbor> iterator() {
            return queue.iterator();
        }
    }

    private final List<LabeledPoint> dataset;
    private final int k;

    public KnnClassifier(List<LabeledPoint> dataset, int k) {
        this.dataset = List.copyOf(dataset);
        if (k < 1 || k > this.dataset.size()) {
            throw new IllegalArgumentException("Число соседей должно быть от 1 до размера набора");
        }
        this.k = k;
    }

    public String predict(Point query) {
        NeighborQueue knn = new NeighborQueue(k);

        for (LabeledPoint labeledPoint : dataset) {
            double currentDistance = query.distanceTo(labeledPoint.point());
            knn.offer(new Neighbor(labeledPoint.label(), currentDistance));
        }

        Map<String, Integer> labelMap = new HashMap<>();
        for (Neighbor neighbor : knn) {
            labelMap.merge(neighbor.label(), 1, Integer::sum);
        }

        int maxVotes = Collections.max(labelMap.values());
        Neighbor winner = null;
        for (Neighbor neighbor : knn) {
            if (labelMap.get(neighbor.label()) == maxVotes
                    && (winner == null || neighbor.compareTo(winner) < 0)) {
                winner = neighbor;
            }
        }
        return winner.label();
    }
}
