package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.config.tls.HardwareProfile;
import com.vetassistant.metrics.MetricNoteRenderer;
import com.vetassistant.metrics.MetricRepository;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Runs local synthesis after recording and stores only validated volatile SOAP sections. */
public final class SoapSynthesisService {
    private final SessionRepository sessionRepository;
    private final AsrTranscriptStore transcriptStore;
    private final SoapDraftRepository draftRepository;
    private final LlamaSidecar llamaSidecar;
    private final SoapSectionParser sectionParser = new SoapSectionParser();
    private final SpeakerRoleAttribution roleAttribution = new SpeakerRoleAttribution();
    private final GroundedSoapNormalizer groundedNormalizer = new GroundedSoapNormalizer();
    private final SynthesisCoordinator synthesisCoordinator;
    private final MetricRepository metricRepository;

    public SoapSynthesisService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            LlamaSidecar llamaSidecar) {
        this(
                sessionRepository,
                transcriptStore,
                draftRepository,
                llamaSidecar,
                new SynthesisCoordinator(HardwareProfile.RTX_HYBRID, new SoloVulkanSwapGate()));
    }

    public SoapSynthesisService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            LlamaSidecar llamaSidecar,
            SynthesisCoordinator synthesisCoordinator) {
        this(
                sessionRepository,
                transcriptStore,
                draftRepository,
                llamaSidecar,
                synthesisCoordinator,
                null);
    }

    public SoapSynthesisService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            LlamaSidecar llamaSidecar,
            SynthesisCoordinator synthesisCoordinator,
            MetricRepository metricRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.draftRepository = Objects.requireNonNull(draftRepository, "draftRepository");
        this.llamaSidecar = Objects.requireNonNull(llamaSidecar, "llamaSidecar");
        this.synthesisCoordinator =
                Objects.requireNonNull(synthesisCoordinator, "synthesisCoordinator");
        this.metricRepository = metricRepository;
    }

    public SoapDraft synthesize(UUID sessionId) {
        return synthesisCoordinator.execute(() -> synthesizeGrounded(sessionId));
    }

    private SoapDraft synthesizeGrounded(UUID sessionId) {
        Session session = getSession(sessionId);
        if (session.recordingState() == RecordingState.RECORDING) {
            throw new IllegalStateException("SYNTHESIS_BEFORE_RECORDING_END");
        }
        List<TranscriptSegment> segments = transcriptStore.findBySessionId(sessionId);
        String prompt = prompt(segments);
        String rawOutput = llamaSidecar.synthesize(prompt);
        SoapSectionParser.SoapSections sections = sectionParser.parse(rawOutput);
        if (!groundedNormalizer.hasGroundedNumbers(sections.sectionS(), segments)
                || !groundedNormalizer.hasGroundedNumbers(sections.sectionO(), segments)) {
            GroundedSoapNormalizer.SoapText grounded = groundedNormalizer.normalize(segments);
            sections =
                    new SoapSectionParser.SoapSections(
                            grounded.sectionS(),
                            grounded.sectionO(),
                            sections.sectionA(),
                            sections.sectionP());
        }
        if (metricRepository != null) {
            String metricText =
                    MetricNoteRenderer.render(metricRepository.findBySessionId(sessionId));
            if (!metricText.isBlank() && !sections.sectionO().contains(metricText)) {
                sections =
                        new SoapSectionParser.SoapSections(
                                sections.sectionS(),
                                appendObjective(sections.sectionO(), metricText),
                                sections.sectionA(),
                                sections.sectionP());
            }
        }
        SoapDraft previous = draftRepository.findBySessionId(sessionId).orElse(null);
        int revision = previous == null ? 0 : previous.revisionCount() + 1;
        return draftRepository.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        sections.sectionS(),
                        sections.sectionO(),
                        sections.sectionA(),
                        sections.sectionP(),
                        false,
                        null,
                        revision,
                        Instant.now()));
    }

    private String appendObjective(String objective, String metricText) {
        return objective.isBlank() ? metricText : objective + "\n" + metricText;
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }

    private String prompt(List<TranscriptSegment> segments) {
        String transcript =
                segments.stream()
                        .map(segment -> roleAttribution.attribute(segment) + ": " + segment.text())
                        .collect(Collectors.joining("\n"));
        return "Create a grounded veterinary SOAP draft as JSON with S, O, A and P string fields. "
                + "Use only the transcript; do not invent facts.\n"
                + transcript;
    }
}
