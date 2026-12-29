package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.vetassistant.consent.ConsentRevokeResult;
import com.vetassistant.consent.ConsentService;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.notegeneration.SoapDraftRepository;
import com.vetassistant.privacy.AuditLogWriter;
import com.vetassistant.privacy.RamPurgeHelper;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.WebSocketSessionRegistry;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SoapDraftConsentPurgeTest {
    @Test
    void shouldPurgeSoapDraftOnConsentRevocation() {
        SessionRepository sessions = new SessionRepository();
        SessionBufferRegistry buffers = new SessionBufferRegistry(new RamPurgeHelper());
        SoapDraftRepository repository = new SoapDraftRepository(buffers);
        UUID sessionId = UUID.randomUUID();
        sessions.save(
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.CONSENT_GRANTED,
                        "v1.3",
                        Instant.now(),
                        false,
                        true,
                        RecordingState.ENDED,
                        null,
                        Instant.now(),
                        null,
                        false));
        repository.save(
                new SoapDraft(
                        UUID.randomUUID(),
                        sessionId,
                        "S",
                        "O",
                        "A",
                        "P",
                        false,
                        null,
                        0,
                        Instant.now()));
        ConsentService consentService =
                new ConsentService(
                        sessions,
                        Mockito.mock(AuditLogWriter.class),
                        buffers,
                        new WebSocketSessionRegistry());

        ConsentRevokeResult result = consentService.revoke(sessionId);

        assertThat(repository.findBySessionId(sessionId)).isEmpty();
        assertThat(result.purgeLatencyMs()).isLessThan(1000);
    }
}
