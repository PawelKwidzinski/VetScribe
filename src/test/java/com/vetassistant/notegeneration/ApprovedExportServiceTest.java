package com.vetassistant.notegeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ApprovedExportServiceTest {
    private SessionRepository sessions;
    private ApprovedExportSnapshotRepository snapshots;
    private ApprovedExportService service;

    @TempDir Path exportDirectory;

    @BeforeEach
    void setUp() {
        sessions = new SessionRepository();
        snapshots = new ApprovedExportSnapshotRepository();
        service = new ApprovedExportService(sessions, snapshots);
    }

    @Test
    void shouldReturnDualFormatPayloadAndPurgeSnapshotAfterDelivery() throws Exception {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));
        SoapDraft draft =
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "edited S",
                        "edited O",
                        "edited A <script>",
                        "edited P",
                        true,
                        Instant.now(),
                        2,
                        Instant.now());
        DiagnosisCodeEntry diagnosis =
                new DiagnosisCodeEntry(
                        UUID.randomUUID(),
                        sessionId,
                        "A01",
                        "VN01",
                        "Rozpoznanie",
                        "Latin name",
                        "Dog",
                        true);
        snapshots.save(new ApprovedExportSnapshot(sessionId, draft, List.of(), List.of(diagnosis)));

        ExportPayload payload = service.getExport(sessionId);

        assertThat(payload.sessionId()).isEqualTo(sessionId);
        assertThat(payload.approved()).isTrue();
        assertThat(payload.html()).contains("edited S", "A01", "VN01", "Rozpoznanie", "Latin name");
        assertThat(payload.html()).contains("&lt;script&gt;").doesNotContain("<script>");
        assertThat(payload.plain())
                .contains("edited S", "A01", "VN01", "Rozpoznanie", "Latin name");
        assertThat(payload.sectionPlain())
                .containsEntry("S", "edited S")
                .containsEntry("O", "edited O")
                .containsEntry("A", "edited A <script>")
                .containsEntry("P", "edited P");
        assertThat(snapshots.findBySessionId(sessionId)).isEmpty();
        try (Stream<Path> files = Files.list(exportDirectory)) {
            assertThat(files).isEmpty();
        }
    }

    @Test
    void shouldRejectUnapprovedSession() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        assertThatThrownBy(() -> service.getExport(sessionId))
                .isInstanceOf(ExportNotApprovedException.class)
                .hasMessage("EXPORT_NOT_APPROVED");
    }

    private Session session(UUID sessionId, boolean approved) {
        return new Session(
                sessionId,
                1,
                Species.Dog,
                ConsentState.CONSENT_GRANTED,
                "v1.3",
                Instant.now(),
                false,
                true,
                approved ? RecordingState.APPROVED : RecordingState.ENDED,
                null,
                Instant.now(),
                null,
                approved);
    }
}
