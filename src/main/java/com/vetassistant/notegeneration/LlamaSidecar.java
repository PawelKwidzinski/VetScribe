package com.vetassistant.notegeneration;

/** Local Bielik/llama.cpp synthesis boundary. */
@FunctionalInterface
public interface LlamaSidecar {
    String synthesize(String prompt);
}
