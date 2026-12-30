package com.vetassistant.session.rooms;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Volatile anonymous-tab lease endpoints; no authentication or persistence is involved. */
@RestController
public class RoomLeaseController {
    private final TabLeaseService leaseService;

    public RoomLeaseController(TabLeaseService leaseService) {
        this.leaseService = leaseService;
    }

    @PostMapping("/api/rooms/{roomId}/lease")
    public ResponseEntity<TabLease> acquire(
            @PathVariable int roomId, @RequestBody AcquireLeaseRequest request) {
        TabLease lease =
                leaseService.acquire(roomId, request.holderTabToken(), request.leaseToken());
        return ResponseEntity.status(HttpStatus.CREATED).body(lease);
    }

    @PostMapping("/api/rooms/{roomId}/lease/takeover")
    public ResponseEntity<TabLease> takeover(
            @PathVariable int roomId, @RequestBody LeaseTakeoverRequest request) {
        return ResponseEntity.ok(
                leaseService.takeover(
                        roomId, request.holderTabToken(), request.leaseToken(), request.confirm()));
    }

    @DeleteMapping("/api/rooms/{roomId}/lease")
    public ResponseEntity<Void> release(@PathVariable int roomId, @RequestParam UUID leaseToken) {
        leaseService.release(roomId, leaseToken);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(RoomLockedException.class)
    public ResponseEntity<Map<String, Object>> roomLocked(RoomLockedException exception) {
        TabLease lease = exception.lease();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "ROOM_LOCKED");
        body.put("message", "Room is locked by another anonymous tab");
        body.put("roomId", lease.roomId());
        body.put("locked", true);
        body.put("tabLocked", true);
        body.put("lockBannerVisible", true);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(RoomLeaseNotFoundException.class)
    public ResponseEntity<Map<String, String>> leaseNotFound(RoomLeaseNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "ROOM_LEASE_NOT_FOUND", "message", exception.getMessage()));
    }

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<Map<String, String>> roomNotFound(RoomNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "ROOM_NOT_FOUND", "message", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "INVALID_REQUEST", "message", exception.getMessage()));
    }
}
