package com.vetassistant.notegeneration;

/** Raised when deterministic synthesis timing exceeds the hard Time-to-SOAP budget. */
public class SynthesisTimeoutException extends RuntimeException {
    private final long elapsedMillis;
    private final long budgetMillis;

    public SynthesisTimeoutException(long elapsedMillis, long budgetMillis) {
        super("TIME_TO_SOAP_EXCEEDED: " + elapsedMillis + " ms > " + budgetMillis + " ms");
        this.elapsedMillis = elapsedMillis;
        this.budgetMillis = budgetMillis;
    }

    public long elapsedMillis() {
        return elapsedMillis;
    }

    public long budgetMillis() {
        return budgetMillis;
    }
}
