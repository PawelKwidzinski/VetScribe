package com.vetassistant.privacy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.Logger;

class AuditLogWriterTest {
    @Test
    void shouldWriteEveryTechnicalFieldAsAnonymizedJson() {
        // AC-2/AC-3: the serialized line contains technical fields only.
        Logger logger = mock(Logger.class);
        AuditLogWriter writer = new AuditLogWriter(logger);
        UUID eventId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        AuditEvent event =
                new AuditEvent(
                        eventId,
                        Instant.parse("2026-01-01T00:00:00Z"),
                        sessionId,
                        AuditEventType.RAM_PURGED,
                        12,
                        BigDecimal.valueOf(12.5),
                        "RAM_PURGED_SUCCESS",
                        "v1.3");

        writer.write(event);

        ArgumentCaptor<String> line = ArgumentCaptor.forClass(String.class);
        verify(logger).info(line.capture());
        assertThat(line.getValue())
                .contains("\"eventId\":\"" + eventId + "\"")
                .contains("\"timestamp\":\"2026-01-01T00:00:00Z\"")
                .contains("\"sessionId\":\"" + sessionId + "\"")
                .contains("\"eventType\":\"RAM_PURGED\"")
                .contains("\"durationSeconds\":12")
                .contains("\"purgeLatencyMs\":12.5")
                .contains("\"status\":\"RAM_PURGED_SUCCESS\"")
                .contains("\"consentClauseVersion\":\"v1.3\"")
                .doesNotContain("owner", "pet", "microchip", "transcript", "clinical");
    }

    @Test
    void shouldExposeImmutableSnapshotsWithoutAllowingHistoryMutation() {
        AuditLogWriter writer = new AuditLogWriter(mock(Logger.class));
        UUID sessionId = UUID.randomUUID();
        AuditEvent first =
                AuditEvent.ramPurgedSuccess(sessionId, new RamPurgeResult(1, Instant.now()));
        writer.write(first);
        List<AuditEvent> snapshot = writer.findAll();

        assertThatThrownBy(() -> snapshot.add(first))
                .isInstanceOf(UnsupportedOperationException.class);

        AuditEvent second =
                AuditEvent.ramPurgedSuccess(sessionId, new RamPurgeResult(2, Instant.now()));
        writer.write(second);
        assertThat(snapshot).containsExactly(first);
        assertThat(writer.findAll()).containsExactly(first, second);
    }

    @Test
    void shouldConfigureAppendOnlyAsyncAuditFile() throws Exception {
        // AC-2: audit output is append-only and asynchronous.
        String configuration = Files.readString(Path.of("src/main/resources/logback-spring.xml"));
        assertThat(configuration)
                .contains("<append>true</append>")
                .contains("AsyncAppender")
                .contains("vetassistant.audit")
                .contains("logs/audit.log");
    }
}
