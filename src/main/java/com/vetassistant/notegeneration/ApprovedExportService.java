package com.vetassistant.notegeneration;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Builds approved export payloads in volatile RAM and consumes the snapshot after delivery. */
public class ApprovedExportService {
    private static final List<String> SECTIONS = List.of("S", "O", "A", "P");

    private final SessionRepository sessionRepository;
    private final ApprovedExportSnapshotRepository snapshotRepository;

    public ApprovedExportService(
            SessionRepository sessionRepository,
            ApprovedExportSnapshotRepository snapshotRepository) {
        this.sessionRepository = sessionRepository;
        this.snapshotRepository = snapshotRepository;
    }

    public ExportPayload getExport(UUID sessionId) {
        Session session = getSession(sessionId);
        if (!session.isApproved()) {
            throw new ExportNotApprovedException();
        }
        ApprovedExportSnapshot snapshot =
                snapshotRepository
                        .findBySessionId(sessionId)
                        .orElseThrow(() -> new ExportSnapshotNotFoundException(sessionId));
        ExportPayload payload = createPayload(snapshot);
        snapshotRepository.remove(sessionId, snapshot);
        return payload;
    }

    private ExportPayload createPayload(ApprovedExportSnapshot snapshot) {
        SoapDraft draft = snapshot.soapDraft();
        Map<String, String> sections = new LinkedHashMap<>();
        sections.put("S", draft.sectionS());
        sections.put("O", draft.sectionO());
        sections.put("A", draft.sectionA());
        sections.put("P", draft.sectionP());
        return new ExportPayload(
                snapshot.sessionId(),
                true,
                renderHtml(snapshot, sections),
                renderPlain(snapshot, sections),
                sections);
    }

    private String renderPlain(ApprovedExportSnapshot snapshot, Map<String, String> sections) {
        StringBuilder plain = new StringBuilder();
        for (String section : SECTIONS) {
            plain.append(section).append('\n').append(sections.get(section)).append("\n\n");
        }
        if (!snapshot.metrics().isEmpty()) {
            plain.append("Metrics\n");
            for (ClinicalMetric metric : snapshot.metrics()) {
                plain.append("- ")
                        .append(metric.canonicalName())
                        .append(": ")
                        .append(metric.valueText());
                if (metric.unit() != null && !metric.unit().isBlank()) {
                    plain.append(' ').append(metric.unit());
                }
                plain.append('\n');
            }
            plain.append('\n');
        }
        if (!snapshot.diagnosisCodes().isEmpty()) {
            plain.append("Diagnosis\n");
            for (DiagnosisCodeEntry diagnosis : snapshot.diagnosisCodes()) {
                plain.append("- ")
                        .append(diagnosis.srwCode())
                        .append(" / ")
                        .append(diagnosis.veNomCode())
                        .append(" — ")
                        .append(diagnosis.officialPolishName())
                        .append(" (")
                        .append(diagnosis.latinName())
                        .append(", ")
                        .append(diagnosis.species())
                        .append(")\n");
            }
        }
        return plain.toString();
    }

    private String renderHtml(ApprovedExportSnapshot snapshot, Map<String, String> sections) {
        StringBuilder html = new StringBuilder("<h1>Notatka zatwierdzona</h1>");
        for (String section : SECTIONS) {
            html.append("<section><h2>")
                    .append(section)
                    .append("</h2><p>")
                    .append(escapeHtml(sections.get(section)))
                    .append("</p></section>");
        }
        if (!snapshot.metrics().isEmpty()) {
            html.append("<h2>Metrics</h2><ul>");
            for (ClinicalMetric metric : snapshot.metrics()) {
                html.append("<li>")
                        .append(escapeHtml(metric.canonicalName()))
                        .append(": ")
                        .append(escapeHtml(metric.valueText()));
                if (metric.unit() != null && !metric.unit().isBlank()) {
                    html.append(' ').append(escapeHtml(metric.unit()));
                }
                html.append("</li>");
            }
            html.append("</ul>");
        }
        if (!snapshot.diagnosisCodes().isEmpty()) {
            html.append("<h2>Diagnosis</h2><ul>");
            for (DiagnosisCodeEntry diagnosis : snapshot.diagnosisCodes()) {
                html.append("<li>")
                        .append(escapeHtml(diagnosis.srwCode()))
                        .append(" / ")
                        .append(escapeHtml(diagnosis.veNomCode()))
                        .append(" — ")
                        .append(escapeHtml(diagnosis.officialPolishName()))
                        .append(" (")
                        .append(escapeHtml(diagnosis.latinName()))
                        .append(", ")
                        .append(escapeHtml(diagnosis.species()))
                        .append(")</li>");
            }
            html.append("</ul>");
        }
        return html.toString();
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }

    private static String escapeHtml(String value) {
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                default -> escaped.append(character);
            }
        }
        return escaped.toString();
    }
}
