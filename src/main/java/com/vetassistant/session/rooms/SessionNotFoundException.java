package com.vetassistant.session.rooms;

/** Raised when a volatile session identifier does not exist. */
public class SessionNotFoundException extends RuntimeException {
    public SessionNotFoundException(String message) {
        super(message);
    }
}
