package com.vetassistant.dictionary;

import com.vetassistant.session.rooms.Session;
import com.vetassistant.session.rooms.SessionNotFoundException;
import com.vetassistant.session.rooms.SessionRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Validates SRW codes against the catalog and stores only grounded volatile entries. */
public final class DiagnosisCodeService {
    private final DiagnosisCatalog catalog;
    private final DiagnosisCodeRepository repository;
    private final SessionRepository sessionRepository;

    public DiagnosisCodeService(
            DiagnosisCatalog catalog,
            DiagnosisCodeRepository repository,
            SessionRepository sessionRepository) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository");
    }

    public DiagnosisCodeEntry addDiagnosisCode(UUID sessionId, String srwCode) {
        Session session = getSession(sessionId);
        if (session.isApproved()) {
            throw new DiagnosisApprovedLockedException();
        }
        if (srwCode == null || srwCode.isBlank()) {
            throw new DiagnosisCodeUnknownException();
        }

        DiagnosisCatalogEntry catalogEntry =
                catalog.findBySrWCode(srwCode).orElseThrow(DiagnosisCodeUnknownException::new);
        return repository.save(
                new DiagnosisCodeEntry(
                        UUID.randomUUID(),
                        sessionId,
                        catalogEntry.srwCode(),
                        catalogEntry.veNomCode(),
                        catalogEntry.officialPolishName(),
                        catalogEntry.latinName(),
                        catalogEntry.species(),
                        true));
    }

    public List<DiagnosisCodeEntry> getDiagnosisCodes(UUID sessionId) {
        getSession(sessionId);
        return repository.findBySessionId(sessionId);
    }

    private Session getSession(UUID sessionId) {
        return sessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException("Session not found: " + sessionId));
    }
}
