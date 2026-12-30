package com.vetassistant.web;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.TranscriptSegmentList;
import com.vetassistant.session.rooms.SessionRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Exposes volatile transcript segments for live UI refresh without persistence. */
@RestController
public class TranscriptController {
    private final AsrTranscriptStore transcriptStore;
    private final SessionRepository sessionRepository;

    public TranscriptController(
            AsrTranscriptStore transcriptStore, SessionRepository sessionRepository) {
        this.transcriptStore = transcriptStore;
        this.sessionRepository = sessionRepository;
    }

    @GetMapping("/api/sessions/{sessionId}/transcript")
    public TranscriptSegmentList getTranscript(@PathVariable UUID sessionId) {
        if (sessionRepository.findById(sessionId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        }
        return new TranscriptSegmentList(transcriptStore.findBySessionId(sessionId));
    }
}
