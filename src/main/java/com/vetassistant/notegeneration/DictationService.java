package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTextNormalizer;
import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.DictationSection;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.SpeechSegment;
import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.asrorchestration.WhisperConfidenceGate;
import com.vetassistant.asrorchestration.WhisperHypothesis;
import com.vetassistant.asrorchestration.WhisperSidecar;
import com.vetassistant.audioingest.PcmResampler;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.SpeakerRole;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Transcribes clinician dictation into volatile transcript and targeted SOAP section storage. */
public class DictationService {
    private final SessionRepository sessionRepository;
    private final AsrTranscriptStore transcriptStore;
    private final SoapDraftRepository draftRepository;
    private final WhisperSidecar whisperSidecar;
    private final AsrTextNormalizer normalizer;
    private final WhisperConfidenceGate confidenceGate = new WhisperConfidenceGate();

    public DictationService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WhisperSidecar whisperSidecar,
            LexiconRepository lexicons) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
        this.transcriptStore = Objects.requireNonNull(transcriptStore, "transcriptStore");
        this.draftRepository = Objects.requireNonNull(draftRepository, "draftRepository");
        this.whisperSidecar = Objects.requireNonNull(whisperSidecar, "whisperSidecar");
        this.normalizer = new AsrTextNormalizer(Objects.requireNonNull(lexicons, "lexicons"));
    }

    public TranscriptSegment transcribe(
            UUID sessionId, DictationSection section, ByteBuffer payload) {
        Session session = getSession(sessionId);
        ensureNotApproved(sessionId);
        if (section == null) {
            throw new IllegalArgumentException("section is required");
        }
        if (payload == null || payload.remaining() % Float.BYTES != 0) {
            throw new IllegalArgumentException("Float32 payload must contain complete samples");
        }
        float[] samples = new float[payload.remaining() / Float.BYTES];
        if (samples.length % 3 != 0) {
            throw new IllegalArgumentException(
                    "Float32 payload must contain complete 48 kHz frames");
        }
        for (int i = 0; i < samples.length; i++) {
            samples[i] = payload.getFloat();
        }
        byte[] pcm = PcmResampler.toPcm16(samples);
        int durationMs = (int) Math.round((pcm.length / 2.0) * 1000.0 / 16_000);
        WhisperHypothesis hypothesis =
                whisperSidecar.transcribe(new SpeechSegment(pcm, 0, durationMs));
        if (!confidenceGate.accepts(hypothesis)) {
            return null;
        }
        String text = normalizer.normalize(hypothesis.text()).trim();
        if (text.isEmpty()) {
            return null;
        }

        ensureNotApproved(sessionId);
        TranscriptSegment segment =
                transcriptStore.add(
                        sessionId,
                        session.roomId(),
                        0,
                        durationMs,
                        text,
                        SpeakerRole.CLINICIAN,
                        true);
        appendToDraft(sessionId, section, text);
        return segment;
    }

    private void appendToDraft(UUID sessionId, DictationSection section, String text) {
        SoapDraft previous =
                draftRepository.findBySessionId(sessionId).orElseGet(() -> emptyDraft(sessionId));
        String current =
                switch (section) {
                    case S -> previous.sectionS();
                    case O -> previous.sectionO();
                    case A -> previous.sectionA();
                    case P -> previous.sectionP();
                };
        String updated = current.isBlank() ? text : current + "\n" + text;
        draftRepository.save(
                new SoapDraft(
                        previous.draftId(),
                        sessionId,
                        section == DictationSection.S ? updated : previous.sectionS(),
                        section == DictationSection.O ? updated : previous.sectionO(),
                        section == DictationSection.A ? updated : previous.sectionA(),
                        section == DictationSection.P ? updated : previous.sectionP(),
                        previous.approved(),
                        previous.approvedTimestamp(),
                        previous.revisionCount() + 1,
                        Instant.now()));
    }

    private SoapDraft emptyDraft(UUID sessionId) {
        return new SoapDraft(
                UUID.randomUUID(), sessionId, "", "", "", "", false, null, 0, Instant.now());
    }

    private void ensureNotApproved(UUID sessionId) {
        Session session = getSession(sessionId);
        if (session.isApproved()) {
            throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
        }
        draftRepository
                .findBySessionId(sessionId)
                .ifPresent(draft -> {
                    if (draft.approved()) {
                        throw new SoapApprovedLockedException("SOAP_APPROVED_LOCKED");
                    }
                });
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
