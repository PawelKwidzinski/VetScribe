package com.vetassistant.consent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST contract for the versioned consent clause. */
@RestController
public class ConsentClauseController {
    private final ConsentClauseProvider clauseProvider;

    public ConsentClauseController(ConsentClauseProvider clauseProvider) {
        this.clauseProvider = clauseProvider;
    }

    @GetMapping("/api/consent/clause")
    public ConsentClause getClause() {
        return clauseProvider.getClause();
    }
}
