package com.vetassistant.web;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionService;
import com.vetassistant.session.rooms.SpeciesInvalidException;
import com.vetassistant.session.rooms.SpeciesSelectionRequest;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Applies species conditioning to a volatile session. */
@RestController
public class SpeciesController {
    private final SessionService sessionService;

    public SpeciesController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PutMapping("/api/sessions/{sessionId}/species")
    public Session selectSpecies(
            @PathVariable UUID sessionId, @RequestBody SpeciesSelectionRequest request) {
        return sessionService.updateSpecies(sessionId, request.species());
    }

    @ExceptionHandler(SessionNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(SessionNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "SESSION_NOT_FOUND", "message", exception.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadableSpecies(
            HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "SPECIES_INVALID", "message", exception.getMessage()));
    }

    @ExceptionHandler(SpeciesInvalidException.class)
    public ResponseEntity<Map<String, String>> invalidSpecies(SpeciesInvalidException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "SPECIES_INVALID", "message", exception.getMessage()));
    }
}
