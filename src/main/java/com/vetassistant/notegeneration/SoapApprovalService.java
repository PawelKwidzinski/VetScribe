package com.vetassistant.notegeneration;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.dictionary.DiagnosisCodeRepository;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.privacy.AuditEventType;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Approves the exact volatile draft and preserves an export snapshot before RAM purge. */
public class SoapApprovalService {
    private final SessionRepository sessionRepository;
    private final SoapDraftRepository draftRepository;
    private final MetricRepository metricRepository;
    private final DiagnosisCodeRepository diagnosisCodeRepository;
    private final ApprovedExportSnapshotRepository snapshotRepository;
    private final SessionBufferRegistry bufferRegistry;
    private final AuditLogWriter auditLogWriter;

    public SoapApprovalService(
            SessionRepository sessionRepository,
            SoapDraftRepository draftRepository,
            MetricRepository metricRepository,
            DiagnosisCodeRepository diagnosisCodeRepository,
            ApprovedExportSnapshotRepository snapshotRepository,
            SessionBufferRegistry bufferRegistry,
            AuditLogWriter auditLogWriter) {
        this.sessionRepository = sessionRepository;
        this.draftRepository = draftRepository;
        this.metricRepository = metricRepository;
        this.diagnosisCodeRepository = diagnosisCodeRepository;
        this.snapshotRepository = snapshotRepository;
        this.bufferRegistry = bufferRegistry;
        this.auditLogWriter = auditLogWriter;
    }

    public ApprovalResult approve(UUID sessionId, ApproveRequest request) {
        Session session = getSession(sessionId);
        if (session.isApproved() || session.recordingState() == RecordingState.APPROVED) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        if (request == null || !request.confirmed()) {
            throw new ApprovalConfirmationException();
        }
        SoapDraft draft =
                draftRepository
                        .findBySessionId(sessionId)
                        .orElseThrow(() -> new SoapDraftNotFoundException(sessionId));
        if (draft.approved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }

        Instant approvedAt = Instant.now();
        SoapDraft approvedDraft =
                new SoapDraft(
                        draft.draftId(),
                        draft.sessionId(),
                        draft.sectionS(),
                        draft.sectionO(),
                        draft.sectionA(),
                        draft.sectionP(),
                        true,
                        approvedAt,
                        draft.revisionCount(),
                        draft.lastModifiedAt());
        draftRepository.save(approvedDraft);
        List<ClinicalMetric> approvedMetrics = metricRepository.findBySessionId(sessionId);
        List<DiagnosisCodeEntry> approvedDiagnosisCodes =
                diagnosisCodeRepository.findBySessionId(sessionId);
        snapshotRepository.save(
                new ApprovedExportSnapshot(
                        sessionId, approvedDraft, approvedMetrics, approvedDiagnosisCodes));
        sessionRepository.save(session.withApproved(approvedAt));
        auditLogWriter.write(
                new AuditEvent(
                        UUID.randomUUID(),
                        approvedAt,
                        sessionId,
                        AuditEventType.NOTE_APPROVED,
                        null,
                        null,
                        "SUCCESS",
                        session.consentClauseVersion()));

        RamPurgeResult purge = bufferRegistry.purge(sessionId);
        auditLogWriter.write(AuditEvent.ramPurgedSuccess(sessionId, purge));
        return new ApprovalResult(
                sessionId, true, approvedAt, purge.purgeLatencyMs(), "RAM_PURGED_SUCCESS", true);
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
