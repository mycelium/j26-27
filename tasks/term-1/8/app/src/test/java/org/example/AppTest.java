package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.nd4j.linalg.factory.Nd4j;

class AppTest {

    @Test
    void appClassifiesDigit() {
        App classUnderTest = new App();

        int digit = classUnderTest.classify(
                Nd4j.zeros(1, 784));

        assertTrue(digit >= 0 && digit <= 9);
    }
}
