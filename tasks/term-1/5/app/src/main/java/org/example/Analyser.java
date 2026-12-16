package org.example;
import java.util.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.io.BufferedReader;


import java.util.regex.Pattern;

import java.io.BufferedWriter;
import java.util.stream.Collectors;



public class Analyser {

    private static final Pattern ELLIPSIS = Pattern.compile("\\.{2,}");
    private static final Pattern GLUED = Pattern.compile("([.!?])(?=\\p{Lu})");

    static final double BOUND = 1.864;   // подобран evaluate по первым 700 отзывам
    static final double DELTA = 0.2;         // ширина нейтральной полосы

    public static String normalizeText(String text) {
        text = ELLIPSIS.matcher(text).replaceAll(". ");
        text = GLUED.matcher(text).replaceAll("$1 ");
        return text.replaceAll("\\s+", " ").trim();
    }
    

    public static Review parseLine(String line) {
        line = deleteHtml(line);
        int ind = line.lastIndexOf(',');
        String review = line.substring(0, ind);
        if(review.startsWith("\"", 0) && review.endsWith("\""))
            review = review.substring(1, review.length() - 1).replace("\"\"", "\"");

        review = normalizeText(review);
        Sentiment sentiment = Sentiment.fromLabel(line.substring(ind+1));
        Review ans = new Review(review, sentiment);
        return ans;
    }

    public static String deleteHtml(String line) {
        StringBuilder sb = new StringBuilder();
        for(int i = 0; i < line.length(); ++i){
            if(line.startsWith("<br />", i)) { sb.append(' '); i += 5; continue; }
            sb.append(line.charAt(i));
        }
        return sb.toString();
    }


    public static List<Review> parseCSV(Path filePath, int limit) throws IOException {
        List<Review> ans = new ArrayList<>();


        try (BufferedReader reader = Files.newBufferedReader(filePath)) {
            String line;
            reader.readLine();

            for(int i = 0; i < limit; ++i){
                line = reader.readLine();
                if(line == null) break;
                Review prod = parseLine(line);
                ans.add(prod);
            }
        
        }
        return ans;
    }

                

    static void compute(Path dataset, int limit, Path out) throws IOException {
        List<Review> reviews = parseCSV(dataset, limit);
        System.out.println("Прочитано отзывов: " + reviews.size());
        SentimentAnalyzer analyzer = new SentimentAnalyzer();
        System.out.println("Пайплайн готов");

        long start = System.currentTimeMillis();
        try (BufferedWriter w = Files.newBufferedWriter(out)) {
            for (int i = 0; i < reviews.size(); ++i) {
                Review r = reviews.get(i);
                List<Integer> scores = analyzer.sentenceScores(r.text());
                String nums = scores.stream().map(String::valueOf).collect(Collectors.joining(","));
                w.write(r.mark() + ";" + nums);
                w.newLine();
                w.flush();                             
                if ((i + 1) % 10 == 0) {
                    System.out.println("Обработано: " + (i + 1) + "/" + reviews.size());
                }
            }
        }
        System.out.println("Время: " + (System.currentTimeMillis() - start) + " мс");
    }

    public static List<ScoredReview> loadScores(Path in) throws IOException {
        List<ScoredReview> res = new ArrayList<>();
        for (String line : Files.readAllLines(in)) {
            String[] parts = line.split(";", -1);
            List<Integer> scores = new ArrayList<>();
            if (!parts[1].isEmpty()) {
                for (String x : parts[1].split(",")) scores.add(Integer.parseInt(x));
            }
            res.add(new ScoredReview(scores, Sentiment.fromLabel(parts[0])));
        }
        return res;
    }


    public static double calcBound(List<ScoredReview> pairs) {
        List<ScoredReview> sorted_pairs = new ArrayList<>(pairs);
        sorted_pairs.sort(Comparator.comparingDouble(ScoredReview::mean));

        int errs = 0;
        for (ScoredReview pair: sorted_pairs) {
            if (pair.expected() == Sentiment.NEGATIVE) errs++;
        }

        int bestErrs = errs;
        double bestBound = sorted_pairs.get(0).mean();

        for(int i = 0; i < sorted_pairs.size(); ++i){
            if(sorted_pairs.get(i).expected() == Sentiment.POSITIVE) errs++;
            else if(sorted_pairs.get(i).expected() == Sentiment.NEGATIVE) errs--;

            boolean last = (i == sorted_pairs.size() - 1);
            if (!last && Double.compare(sorted_pairs.get(i).mean(), sorted_pairs.get(i + 1).mean()) == 0) {
                continue;                       // одинаковые средние: границу здесь ставить нельзя
            }
            if (errs < bestErrs) {
                bestErrs = errs;
                bestBound = last ? Math.nextUp(sorted_pairs.get(i).mean())
                            : (sorted_pairs.get(i).mean() + sorted_pairs.get(i + 1).mean()) / 2.0;
            }
        }

        return bestBound;  // лучшая граница
    }


    public static double accuracy(List<ScoredReview> pairs, double t) {
        if (pairs.isEmpty()) return 0.0;
        int correct = 0;
        for(int i = 0; i < pairs.size(); ++i){
            Sentiment curValue = pairs.get(i).mean() < t ? Sentiment.NEGATIVE : Sentiment.POSITIVE;
            if(curValue == pairs.get(i).expected()) correct++;
        }

        return (double)correct / pairs.size();
    }

    public static Sentiment classify(List<Integer> scores, double t, double delta) {
        if (scores.isEmpty()) return Sentiment.NEUTRAL;   
        double mean = scores.stream().mapToInt(Integer::intValue).average().orElse(2.0);
        if (mean < t - delta) return Sentiment.NEGATIVE;
        if (mean > t + delta) return Sentiment.POSITIVE;
        return Sentiment.NEUTRAL;
    }

    public static void evaluate(Path scoresFile) throws IOException {
        List<ScoredReview> all = loadScores(scoresFile);
        int split = all.size() * 7 / 10;
        List<ScoredReview> train = all.subList(0, split);
        List<ScoredReview> test = all.subList(split, all.size());

        double t = calcBound(train);
        System.out.printf("Порог: %.3f%n", t);
        System.out.printf("Accuracy на проверке: %.3f%n", accuracy(test, t));

        for (double delta : new double[]{0.1, 0.2, 0.3}) {
            int neutral = 0, correct = 0, decided = 0;
            for (ScoredReview s : test) {
                Sentiment p = classify(s.scores(), t, delta);
                if (p == Sentiment.NEUTRAL) { neutral++; continue; }
                decided++;
                if (p == s.expected()) correct++;
            }
            System.out.printf("delta=%.1f: NEUTRAL %d из %d, accuracy на остальных %.3f%n",
                    delta, neutral, test.size(), decided == 0 ? 0.0 : (double) correct / decided);
        }
    }


    public static void label(Path dataset, int limit, Path out) throws IOException {
        List<Review> reviews = new ArrayList<>();
        reviews = parseCSV(dataset, limit);
        SentimentAnalyzer analyzer = new SentimentAnalyzer();

        try(BufferedWriter w = Files.newBufferedWriter(out)) {
            w.write("номер,эталон,оценка");
            w.newLine();
            for(int i = 0; i < reviews.size(); ++i){
                Review r = reviews.get(i);
                /* ScoredReview r = new ScoredReview();
                r = reviews.get(i); */
                Sentiment p = classify(analyzer.sentenceScores(r.text()), BOUND, DELTA);
                w.write(i+1 + ", " + r.mark() + ", " + p);
                w.newLine();
                w.flush();
                if ((i + 1) % 10 == 0) System.out.println("Обработано: " + (i + 1) + "/" + reviews.size());
            }
        }
    }

    public static void main(String[] args) throws IOException {

        if (args.length >= 4 && args[0].equals("compute")) {
            compute(Path.of(args[1]), Integer.parseInt(args[2]), Path.of(args[3]) );
        } else if (args.length >= 2 && args[0].equals("evaluate")) {
            evaluate(Path.of(args[1]));
        } else if (args.length >= 4 && args[0].equals("label")) {
            label(Path.of(args[1]), Integer.parseInt(args[2]), Path.of(args[3]));
        }
        else{
            System.err.println("  compute <датасет> <limit> <файл оценок>");
            System.err.println("  evaluate <файл оценок>");
            System.err.println("  label <датасет> <limit> <файл результата>");
            System.exit(1);
        }

}
}

