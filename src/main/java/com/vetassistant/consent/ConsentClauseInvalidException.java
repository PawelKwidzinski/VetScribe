package com.vetassistant.consent;

/** Raised when consent clause version or explicit confirmation is invalid. */
public class ConsentClauseInvalidException extends RuntimeException {
    public ConsentClauseInvalidException(String message) {
        super(message);
    }
}
