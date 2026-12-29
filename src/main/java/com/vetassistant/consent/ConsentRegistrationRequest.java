package com.vetassistant.consent;

/** Explicit oral-consent registration payload. */
public record ConsentRegistrationRequest(String clauseVersion, boolean consentConfirmed) {}
