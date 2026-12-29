package com.vetassistant.dictionary;

/** Raised when catalog pagination violates the API bounds. */
public class DiagnosisCatalogInvalidPaginationException extends RuntimeException {
    public DiagnosisCatalogInvalidPaginationException() {
        super("page must be at least 1 and limit must be between 1 and 100");
    }
}
