package com.vetassistant.session.rooms;

/** Raised when a recording transition is attempted without consent. */
public class ConsentRequiredException extends RuntimeException {
    public ConsentRequiredException(String message) {
        super(message);
    }
}
