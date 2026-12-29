package com.vetassistant.dictionary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.privacy.RamPurgeResult;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DiagnosisCodeServiceTest {
    private SessionRepository sessions;
    private SessionBufferRegistry buffers;
    private DiagnosisCodeRepository repository;
    private DiagnosisCodeService service;

    @BeforeEach
    void setUp() throws IOException {
        DiagnosisCatalog catalog =
                new DiagnosisCatalogLoader().load(Path.of("assets/srw-vet-pl.csv"));
        sessions = new SessionRepository();
        buffers = new SessionBufferRegistry(new RamPurgeHelper());
        repository = new DiagnosisCodeRepository(buffers);
        service = new DiagnosisCodeService(catalog, repository, sessions);
    }

    @Test
    void shouldCreateGroundedDiagnosisCodeFromCatalog() {
        // AC-1: a valid SRW code derives every grounded field in volatile RAM.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        DiagnosisCodeEntry result = service.addDiagnosisCode(sessionId, "SRW-STO-001");

        assertThat(result.diagnosisEntryId()).isNotNull();
        assertThat(result.sessionId()).isEqualTo(sessionId);
        assertThat(result.srwCode()).isEqualTo("SRW-STO-001");
        assertThat(result.veNomCode()).isEqualTo("Periodontal disease");
        assertThat(result.officialPolishName()).isEqualTo("Choroba przyzębia");
        assertThat(result.latinName()).isEqualTo("Morbus periodontalis");
        assertThat(result.species()).isEqualTo("Pies / Kot");
        assertThat(result.validated()).isTrue();
        assertThat(repository.findBySessionId(sessionId)).containsExactly(result);
    }

    @Test
    void shouldRejectUnknownDiagnosisCode() {
        // AC-2: unknown and missing SRW codes are explicitly rejected.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));

        assertThatThrownBy(() -> service.addDiagnosisCode(sessionId, "UNKNOWN"))
                .isInstanceOf(DiagnosisCodeUnknownException.class)
                .hasMessage("DIAGNOSIS_CODE_UNKNOWN");
        assertThatThrownBy(() -> service.addDiagnosisCode(sessionId, " "))
                .isInstanceOf(DiagnosisCodeUnknownException.class)
                .hasMessage("DIAGNOSIS_CODE_UNKNOWN");
    }

    @Test
    void shouldReturnValidatedGroundedDiagnosisCodes() {
        // AC-3: validated entries are available for the later approved export snapshot.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        DiagnosisCodeEntry entry = service.addDiagnosisCode(sessionId, "SRW-STO-001");

        assertThat(service.getDiagnosisCodes(sessionId)).containsExactly(entry);
    }

    @Test
    void shouldRejectApprovedSessionEdit() {
        // AC-3: approved sessions are locked against diagnosis edits.
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, true));

        assertThatThrownBy(() -> service.addDiagnosisCode(sessionId, "SRW-STO-001"))
                .isInstanceOf(DiagnosisApprovedLockedException.class)
                .hasMessage("SOAP_APPROVED_LOCKED");
    }

    @Test
    void shouldPurgeGroundedCodesWithSessionBuffers() {
        UUID sessionId = UUID.randomUUID();
        sessions.save(session(sessionId, false));
        service.addDiagnosisCode(sessionId, "SRW-STO-001");

        RamPurgeResult purge = buffers.purge(sessionId);

        assertThat(repository.findBySessionId(sessionId)).isEmpty();
        assertThat(purge.purgeLatencyMs()).isLessThan(1000);
    }

    private Session session(UUID id, boolean approved) {
        return new Session(
                id,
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
