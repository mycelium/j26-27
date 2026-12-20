package org.demakov.model;

import java.util.Locale;

public enum Sentiment {
    POSITIVE,
    NEGATIVE,
    NEUTRAL;

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
