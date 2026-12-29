package com.vetassistant.web;

import com.vetassistant.dictionary.DiagnosisCatalog;
import com.vetassistant.dictionary.DiagnosisCatalogEntry;
import com.vetassistant.dictionary.DiagnosisCatalogEntryNotFoundException;
import com.vetassistant.dictionary.DiagnosisCatalogInvalidPaginationException;
import com.vetassistant.dictionary.DiagnosisCatalogList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only SRW/VeNom diagnosis catalog endpoints backed by the boot-loaded map. */
@RestController
public class DiagnosisCatalogController {
    private static final String DEFAULT_PAGE = "1";
    private static final String DEFAULT_LIMIT = "20";
    private static final int MAX_LIMIT = 100;

    private final DiagnosisCatalog catalog;

    public DiagnosisCatalogController(DiagnosisCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/diagnosis/catalog")
    public DiagnosisCatalogList listCatalog(
            @RequestParam(defaultValue = DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = DEFAULT_LIMIT) int limit) {
        if (page < 1 || limit < 1 || limit > MAX_LIMIT) {
            throw new DiagnosisCatalogInvalidPaginationException();
        }

        List<DiagnosisCatalogEntry> entries =
                catalog.entries().values().stream()
                        .sorted(Comparator.comparing(DiagnosisCatalogEntry::srwCode))
                        .toList();
        long requestedStart = (long) (page - 1) * limit;
        int fromIndex = (int) Math.min(requestedStart, entries.size());
        int toIndex = Math.min(fromIndex + limit, entries.size());
        return new DiagnosisCatalogList(entries.subList(fromIndex, toIndex));
    }

    @GetMapping("/api/diagnosis/catalog/{srwCode}")
    public DiagnosisCatalogEntry lookup(@PathVariable String srwCode) {
        return catalog.findBySrWCode(srwCode)
                .orElseThrow(() -> new DiagnosisCatalogEntryNotFoundException(srwCode));
    }

    @ExceptionHandler(DiagnosisCatalogEntryNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(
            DiagnosisCatalogEntryNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("DIAGNOSIS_CATALOG_ENTRY_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(DiagnosisCatalogInvalidPaginationException.class)
    public ResponseEntity<Map<String, String>> invalidPagination(
            DiagnosisCatalogInvalidPaginationException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(error("DIAGNOSIS_CATALOG_INVALID_PAGINATION", exception.getMessage()));
    }

    private Map<String, String> error(String code, String message) {
        return Map.of("code", code, "error", code, "message", message);
    }
}
