
package org.example;

import edu.stanford.nlp.pipeline.StanfordCoreNLP;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    private static StanfordCoreNLP pipeline;

    @BeforeAll
    static void setUp() {
        Properties properties = new Properties();
        properties.setProperty(
                "annotators",
                "tokenize,ssplit,parse,sentiment"
        );

        pipeline = new StanfordCoreNLP(properties);
    }

    @Test
    void testPositiveSentiment() {
        String review =
                "This movie is absolutely wonderful, brilliant and amazing!";

        String result = App.analyzeSentiment(pipeline, review);

        assertEquals("positive", result);
    }

    @Test
    void testNegativeSentiment() {
        String review =
                "This movie is terrible, boring and absolutely awful!";

        String result = App.analyzeSentiment(pipeline, review);

        assertEquals("negative", result);
    }

    @Test
    void testEmptyReview() {
        String result = App.analyzeSentiment(pipeline, "");

        assertEquals("neutral", result);
    }

    @Test
    void testHtmlTags() {
        String review =
                "This movie is <br /> absolutely wonderful and amazing!";

        String result = App.analyzeSentiment(pipeline, review);

        assertEquals("positive", result);
    }

    @Test
    void testClassification() {
        assertEquals("negative", App.classify(0.5));
        assertEquals("negative", App.classify(1.5));

        assertEquals("neutral", App.classify(2.0));

        assertEquals("positive", App.classify(2.5));
        assertEquals("positive", App.classify(4.0));
    }
}
