package sycheva.sentiment;
import edu.stanford.nlp.pipeline.*;
import java.util.Properties;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;
import java.io.FileWriter;
import java.io.FileReader;
import java.io.IOException;

public class App {
    static StanfordCoreNLP pipeline;

    static StanfordCoreNLP createPipeline() {
        Properties props = new Properties();
        props.setProperty("annotators", "tokenize, ssplit, pos, parse, sentiment");
        props.setProperty("parse.maxlen", "80");
        props.setProperty("parse.model", "edu/stanford/nlp/models/srparser/englishSR.ser.gz");
        props.setProperty("parse.binaryTrees", "true");
        return new StanfordCoreNLP(props);
    }

    static String analyzeReview(String review){
        CoreDocument doc = new CoreDocument(review);
        pipeline.annotate(doc);
        
        int positive = 0;
        int negative = 0;

        for (CoreSentence sentence : doc.sentences()){
            String sentiment = sentence.sentiment();

            if ("Very positive".equals(sentiment) || "Positive".equals(sentiment)) {
                positive += 1;
            }
            else if ("Very negative".equals(sentiment) || "Negative".equals(sentiment)){
                negative += 1;
            }
        }

        String result;
        if (positive > negative){
            result = "Positive";
        }
        else if (negative > positive){
            result = "Negative";
        }
        else{
            result = "Neutral";
        }
        return result;
    }

    private static void readDataset(int limit) throws IOException, CsvValidationException{
        try (CSVReader reader = new CSVReader(new FileReader("data/IMDB Dataset.csv"));
            CSVWriter writer = new CSVWriter(new FileWriter("results.csv"))) {
            String[] header = reader.readNext();
            writer.writeNext(new String[] {"id", "expected", "predicted"});
            String[] line;

            int cnt = 0;
            int correct = 0;
            int neutralCount = 0;

            while (cnt < limit && (line = reader.readNext()) != null){
                String review = line[0].replaceAll("<br\\s*/?>", " ");
                String sentiment = line[1];
                System.out.println("Обрабатывается отзыв №" + (cnt + 1) + ", длина: " + review.length());
                String predicted = analyzeReview(review).toLowerCase();
                System.out.println("№" + (cnt + 1) + ": predicted=" + predicted + ", expected=" + sentiment);
                writer.writeNext(new String[] {String.valueOf(cnt + 1), sentiment, predicted});

                if ("neutral".equals(predicted)){
                    neutralCount += 1;
                }

                if (sentiment.equals(predicted)){
                    correct += 1;
                }
                cnt += 1;
            }

            double accuracy = 0;
            if (cnt == 0){
                System.out.println("No reviews processed.");
                return;
            }
            
            accuracy = (double)correct / cnt * 100;
            int decided = cnt - neutralCount;

            System.out.printf("Обработано отзывов: %d%n", cnt);
            System.out.printf("Нейтральных ответов: %d%n", neutralCount);
            System.out.printf("Точность по всем отзывам: %.2f%%%n", accuracy);

            if (decided > 0) {
                double accuracyDecided = (double)correct / decided * 100;
                System.out.printf("Точность без нейтральных: %.2f%%%n", accuracyDecided);
            }    
        }
    }
    public static void main(String[] args) {
        pipeline = createPipeline();
        int limit = args.length > 0 ? Integer.parseInt(args[0]) : 100;
        System.out.println("CoreNLP успешно инициализирован!");
        try{
            readDataset(limit);
        } 
        catch(IOException | CsvValidationException e){
            System.out.println(e.getMessage());
        }
        
    }
}
