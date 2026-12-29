package com.vetassistant.dictionary;

/** Request to ground one SRW diagnosis code for a volatile session. */
public record DiagnosisCodeRequest(String srwCode) {}
