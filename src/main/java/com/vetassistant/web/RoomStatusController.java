package com.vetassistant.web;

import com.vetassistant.notegeneration.SynthesisCoordinator;
import com.vetassistant.session.rooms.RoomStatusService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Read-only OpenAPI room status endpoint. */
@RestController
public class RoomStatusController {
    private final RoomStatusService statusService;
    private final SynthesisCoordinator synthesisCoordinator;

    public RoomStatusController(
            RoomStatusService statusService, SynthesisCoordinator synthesisCoordinator) {
        this.statusService = statusService;
        this.synthesisCoordinator = synthesisCoordinator;
    }

    @GetMapping("/api/rooms/{roomId}")
    public ResponseEntity<?> get(@PathVariable String roomId) {
        final int parsedRoomId;
        try {
            parsedRoomId = Integer.parseInt(roomId);
        } catch (NumberFormatException exception) {
            return notFound(roomId);
        }
        if (parsedRoomId < 1 || parsedRoomId > 3) {
            return notFound(roomId);
        }
        Integer queuePosition =
                synthesisCoordinator == null
                        ? null
                        : synthesisCoordinator.queuePosition(parsedRoomId);
        return ResponseEntity.ok(statusService.status(parsedRoomId, queuePosition));
    }

    private ResponseEntity<Map<String, String>> notFound(String roomId) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "ROOM_NOT_FOUND", "roomId", roomId));
    }
}
