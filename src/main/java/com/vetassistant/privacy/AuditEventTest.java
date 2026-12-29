package com.vetassistant.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditEventTest {
    @Test
    void shouldContainOnlyTechnicalAuditFields() {
        // AC-2/AC-3: no owner, pet, microchip, transcript or clinical fields exist.
        assertThat(AuditEvent.class.getRecordComponents())
                .extracting(RecordComponent::getName)
                .containsExactly(
                        "eventId",
                        "timestamp",
                        "sessionId",
                        "eventType",
                        "durationSeconds",
                        "purgeLatencyMs",
                        "status",
                        "consentClauseVersion");
    }

    @Test
    void shouldRejectUnsafeStatusAndConsentClauseValues() {
        // AC-3: free-text identity or clinical content cannot enter the audit record.
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() ->
                        new AuditEvent(
                                id,
                                Instant.now(),
                                id,
                                AuditEventType.ERROR,
                                null,
                                null,
                                "owner name",
                                null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() ->
                        new AuditEvent(
                                id,
                                Instant.now(),
                                id,
                                AuditEventType.CONSENT_GRANTED,
                                null,
                                null,
                                "SUCCESS",
                                "v2.0"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
