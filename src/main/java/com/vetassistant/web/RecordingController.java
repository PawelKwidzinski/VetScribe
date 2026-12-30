package com.vetassistant.web;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionService;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/** Serves the Screen 2 recording cockpit. */
@Controller
public class RecordingController {
    private final SessionService sessionService;
    private final TemplateEngine templateEngine;

    public RecordingController(SessionService sessionService, TemplateEngine templateEngine) {
        this.sessionService = sessionService;
        this.templateEngine = templateEngine;
    }

    @GetMapping("/rooms/{roomId}/recording")
    public ResponseEntity<String> recording(
            @PathVariable int roomId, @RequestParam UUID sessionId) {
        if (roomId < 1 || roomId > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "roomId must be 1, 2 or 3");
        }
        Session session = sessionService.get(sessionId);
        if (session.roomId() != roomId) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Session does not belong to room");
        }
        StringOutput output = new StringOutput();
        templateEngine.render(
                "rooms/recording.jte",
                Map.of(
                        "sessionId",
                        sessionId,
                        "roomId",
                        roomId,
                        "recordingState",
                        session.recordingState().name(),
                        "consentState",
                        session.consentState().name()),
                output);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(output.toString());
    }
}
