package com.vetassistant.asrorchestration;

/** Technical sidecar failure; no clinical payload is included in the exception. */
public class AsrSidecarException extends RuntimeException {
    private final boolean timeout;

    public AsrSidecarException(String message, boolean timeout, Throwable cause) {
        super(message, cause);
        this.timeout = timeout;
    }

    public boolean isTimeout() {
        return timeout;
    }

    public String code() {
        return timeout ? "ASR_TIMEOUT" : "ASR_SIDECAR_ERROR";
    }
}
