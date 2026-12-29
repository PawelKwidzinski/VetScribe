package com.vetassistant.session.rooms;

/** Raised when a species selection is not Dog, Cat or Other. */
public class SpeciesInvalidException extends RuntimeException {
    public SpeciesInvalidException(String message) {
        super(message);
    }
}
