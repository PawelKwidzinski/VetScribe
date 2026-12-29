package com.vetassistant.session.rooms;

/** Request to create a volatile consultation session. */
public record CreateSessionRequest(int roomId, Species species) {}
