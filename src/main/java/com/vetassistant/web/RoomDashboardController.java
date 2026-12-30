package com.vetassistant.web;

import com.vetassistant.notegeneration.SynthesisCoordinator;
import com.vetassistant.session.rooms.RoomStatus;
import com.vetassistant.session.rooms.RoomStatusService;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/** Zero-auth LAN dashboard and its volatile room-status API. */
@Controller
public class RoomDashboardController {
    private final RoomStatusService statusService;
    private final SynthesisCoordinator synthesisCoordinator;
    private final TemplateEngine templateEngine;

    @Autowired
    public RoomDashboardController(
            RoomStatusService statusService,
            SynthesisCoordinator synthesisCoordinator,
            TemplateEngine templateEngine) {
        this.statusService = statusService;
        this.synthesisCoordinator = synthesisCoordinator;
        this.templateEngine = templateEngine;
    }

    /** Convenience constructor for isolated tests without synthesis coordination. */
    public RoomDashboardController(RoomStatusService statusService, TemplateEngine templateEngine) {
        this(statusService, null, templateEngine);
    }

    @GetMapping({"/", "/rooms"})
    public ResponseEntity<String> dashboardPage() {
        RoomDashboard dashboard = buildDashboard();
        StringOutput output = new StringOutput();
        templateEngine.render("index.jte", Map.of("rooms", dashboard.rooms()), output);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(output.toString());
    }

    @GetMapping("/api/rooms")
    @ResponseBody
    public RoomDashboard getDashboard() {
        return buildDashboard();
    }

    private RoomDashboard buildDashboard() {
        List<RoomStatus> rooms = List.of(status(1), status(2), status(3));
        return new RoomDashboard(rooms);
    }

    private RoomStatus status(int roomId) {
        Integer queuePosition =
                synthesisCoordinator == null ? null : synthesisCoordinator.queuePosition(roomId);
        return statusService.status(roomId, queuePosition);
    }
}
