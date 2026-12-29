package com.vetassistant.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.asrorchestration.TranscriptSegment;
import com.vetassistant.dictionary.DiagnosisCatalogEntry;
import com.vetassistant.dictionary.DiagnosisCodeEntry;
import com.vetassistant.metrics.ClinicalMetric;
import com.vetassistant.notegeneration.SoapDraft;
import com.vetassistant.privacy.AuditEvent;
import com.vetassistant.session.rooms.AudioRingBuffer;
import com.vetassistant.session.rooms.ConsentState;
import com.vetassistant.session.rooms.RecordingState;
import com.vetassistant.session.rooms.RoomContext;
import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.Species;
import com.vetassistant.session.rooms.TabLease;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VolatileRecordsTest {
    @Test
    void shouldDefineSessionRecordContract() {
        // AC-1: Session mirrors the volatile consent and recording state contract.
        assertThat(recordComponents(Session.class))
                .containsExactly(
                        "sessionId",
                        "roomId",
                        "species",
                        "consentState",
                        "consentClauseVersion",
                        "consentTimestamp",
                        "clinicianOnly",
                        "oralConsent",
                        "recordingState",
                        "leaseToken",
                        "startedAt",
                        "endedAt",
                        "isApproved");

        UUID sessionId = UUID.randomUUID();
        Session session =
                new Session(
                        sessionId,
                        1,
                        Species.Dog,
                        ConsentState.AWAITING_CONSENT,
                        null,
                        null,
                        false,
                        null,
                        RecordingState.RECORDING,
                        null,
                        null,
                        null,
                        false);
        assertThat(session.sessionId()).isEqualTo(sessionId);
        assertThatThrownBy(() -> session(0, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> session(1, "v2.0")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldMirrorRemainingVolatileRecordContracts() {
        // AC-2: every runtime structure mirrors its entity fields.
        assertThat(recordComponents(TranscriptSegment.class))
                .containsExactly(
                        "segmentId",
                        "sessionId",
                        "roomId",
                        "sequenceOrder",
                        "text",
                        "utteranceStartMs",
                        "utteranceEndMs",
                        "speakerRole",
                        "confidenceAccepted");
        assertThat(recordComponents(ClinicalMetric.class))
                .containsExactly(
                        "metricId",
                        "sessionId",
                        "canonicalName",
                        "row",
                        "valueText",
                        "numericValue",
                        "unit",
                        "status",
                        "amberWarning",
                        "manuallyEdited",
                        "editMark",
                        "source",
                        "isCrucial",
                        "custom",
                        "speciesNormHint");
        assertThat(recordComponents(SoapDraft.class))
                .containsExactly(
                        "draftId",
                        "sessionId",
                        "sectionS",
                        "sectionO",
                        "sectionA",
                        "sectionP",
                        "approved",
                        "approvedTimestamp",
                        "revisionCount",
                        "lastModifiedAt");
        assertThat(recordComponents(DiagnosisCatalogEntry.class))
                .containsExactly(
                        "srwCode",
                        "category",
                        "officialPolishName",
                        "latinName",
                        "veNomCode",
                        "species",
                        "diagnosticStatus",
                        "estimatedPrevalence");
        assertThat(recordComponents(DiagnosisCodeEntry.class))
                .containsExactly(
                        "diagnosisEntryId",
                        "sessionId",
                        "srwCode",
                        "veNomCode",
                        "officialPolishName",
                        "latinName",
                        "species",
                        "validated");
        assertThat(recordComponents(RoomContext.class))
                .containsExactly(
                        "roomId",
                        "activeSessionId",
                        "synthesisQueuePosition",
                        "tabLeaseToken",
                        "tabLocked");
        assertThat(recordComponents(AudioRingBuffer.class))
                .containsExactly(
                        "bufferId",
                        "roomId",
                        "sampleRate",
                        "maxDurationSeconds",
                        "capacityBytes",
                        "frames",
                        "isPurged");
        assertThat(recordComponents(TabLease.class))
                .containsExactly(
                        "leaseId",
                        "roomId",
                        "leaseToken",
                        "holderTabToken",
                        "locked",
                        "lockBannerVisible",
                        "createdAt");
        assertThat(recordComponents(AuditEvent.class))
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
    void shouldKeepRuntimeStateVolatileAndFreeOfIdentityFields() throws Exception {
        // AC-3: records are RAM-only DTOs; schema.sql is reference DDL, not an ORM mapping.
        List<Class<?>> types =
                List.of(
                        Session.class,
                        TranscriptSegment.class,
                        ClinicalMetric.class,
                        SoapDraft.class,
                        DiagnosisCatalogEntry.class,
                        DiagnosisCodeEntry.class,
                        AuditEvent.class,
                        RoomContext.class,
                        AudioRingBuffer.class,
                        TabLease.class);
        Set<String> forbidden =
                Set.of("ownerName", "petName", "microchipId", "transcriptText", "clinicalData");
        for (Class<?> type : types) {
            assertThat(type.isRecord()).as(type.getName()).isTrue();
            assertThat(type.getAnnotations())
                    .noneMatch(annotation ->
                            annotation
                                    .annotationType()
                                    .getName()
                                    .equals("jakarta.persistence.Entity"));
            assertThat(recordComponents(type)).doesNotContainAnyElementsOf(forbidden);
        }
        String schema = Files.readString(Path.of(".prodready/define/data-model/schema.sql"));
        assertThat(schema).startsWith("-- Reference DDL contract only.");
        assertThat(schema).contains("Database = NONE and ORM = NONE.");
    }

    private static Session session(int roomId, String clauseVersion) {
        return new Session(
                UUID.randomUUID(),
                roomId,
                Species.Dog,
                ConsentState.AWAITING_CONSENT,
                clauseVersion,
                null,
                false,
                null,
                RecordingState.RECORDING,
                null,
                null,
                null,
                false);
    }

    private static List<String> recordComponents(Class<?> type) {
        return java.util.Arrays.stream(type.getRecordComponents())
                .map(RecordComponent::getName)
                .toList();
    }
}
