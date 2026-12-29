package com.vetassistant.web;

import com.vetassistant.consent.ConsentClauseProvider;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/** Serves the room consent screen using the JTE template engine. */
@Controller
public class RoomController {
    private final ConsentClauseProvider clauseProvider;
    private final TemplateEngine templateEngine;

    public RoomController(ConsentClauseProvider clauseProvider, TemplateEngine templateEngine) {
        this.clauseProvider = clauseProvider;
        this.templateEngine = templateEngine;
    }

    @GetMapping("/rooms/{roomId}")
    public ResponseEntity<String> room(@PathVariable int roomId) {
        if (roomId < 1 || roomId > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "roomId must be 1, 2 or 3");
        }
        StringOutput output = new StringOutput();
        templateEngine.render(
                "rooms/room.jte",
                Map.of("roomId", roomId, "clause", clauseProvider.getClause()),
                output);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(output.toString());
    }
}
