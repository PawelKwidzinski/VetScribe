package com.vetassistant.privacy;

/** A volatile buffer that can be cleared deterministically. */
@FunctionalInterface
public interface RamPurgeable {
    void clear();
}
