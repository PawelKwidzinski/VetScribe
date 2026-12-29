package com.vetassistant.notegeneration;

/** Technical Bielik sidecar failure without clinical payload. */
public class LlamaSidecarException extends RuntimeException {
    private final boolean timeout;

    public LlamaSidecarException(String message, boolean timeout, Throwable cause) {
        super(message, cause);
        this.timeout = timeout;
    }

    public boolean isTimeout() {
        return timeout;
    }

    public String code() {
        return timeout ? "LLM_TIMEOUT" : "LLM_SIDECAR_ERROR";
    }
}
