package com.vetassistant.web;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.FailSafeMetricService;
import com.vetassistant.notegeneration.ApprovedExportSnapshot;
import com.vetassistant.notegeneration.ApprovedExportSnapshotRepository;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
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

/** Screen 3 clinician review with volatile SOAP and metric chips. */
@Controller
public class ReviewController {
    private final SessionRepository sessionRepository;
    private final FailSafeMetricService metricService;
    private final SoapDraftRepository draftRepository;
    private final ApprovedExportSnapshotRepository snapshotRepository;
    private final DiagnosisCodeRepository diagnosisCodeRepository;
    private final TemplateEngine templateEngine;

    public ReviewController(
            SessionRepository sessionRepository,
            FailSafeMetricService metricService,
            SoapDraftRepository draftRepository,
            ApprovedExportSnapshotRepository snapshotRepository,
            DiagnosisCodeRepository diagnosisCodeRepository,
            TemplateEngine templateEngine) {
        this.sessionRepository = sessionRepository;
        this.metricService = metricService;
        this.draftRepository = draftRepository;
        this.snapshotRepository = snapshotRepository;
        this.diagnosisCodeRepository = diagnosisCodeRepository;
        this.templateEngine = templateEngine;
    }

    @GetMapping("/rooms/{roomId}/review")
    public ResponseEntity<String> review(@PathVariable int roomId, @RequestParam UUID sessionId) {
        if (roomId < 1 || roomId > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "roomId must be 1, 2 or 3");
        }
        Session session = null;
        if (sessionRepository != null) {
            session =
                    sessionRepository
                            .findById(sessionId)
                            .orElseThrow(() ->
                                    new SessionNotFoundException(
                                            "Session not found: " + sessionId));
        }
        boolean approved = session != null && session.isApproved();
        ApprovedExportSnapshot snapshot =
                approved ? snapshotRepository.findBySessionId(sessionId).orElse(null) : null;
        List<ClinicalMetric> metrics =
                snapshot != null ? snapshot.metrics() : metricService.getMetrics(sessionId);
        SoapDraft draft =
                snapshot != null
                        ? snapshot.soapDraft()
                        : draftRepository
                                .findBySessionId(sessionId)
                                .orElseGet(() -> emptyDraft(sessionId));
        List<DiagnosisCodeEntry> diagnosisCodes =
                snapshot != null
                        ? snapshot.diagnosisCodes()
                        : diagnosisCodeRepository.findBySessionId(sessionId);
        Map<String, Object> model = new HashMap<>();
        model.put("sessionId", sessionId);
        model.put("roomId", roomId);
        model.put("metrics", metrics);
        model.put("soapDraft", draft);
        model.put("diagnosisCodes", diagnosisCodes);
        model.put("approved", approved || draft.approved());
        StringOutput output = new StringOutput();
        templateEngine.render("rooms/review.jte", model, output);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .body(output.toString());
    }

    private SoapDraft emptyDraft(UUID sessionId) {
        return new SoapDraft(
                UUID.randomUUID(),
                sessionId,
                "",
                "",
                "",
                "",
                false,
                null,
                0,
                java.time.Instant.now());
    }
}
