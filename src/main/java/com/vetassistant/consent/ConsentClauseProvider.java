package com.vetassistant.consent;

import java.util.List;
import org.springframework.stereotype.Component;

/** Provides the single versioned consent clause used by UI and API. */
@Component
public class ConsentClauseProvider {
    public ConsentClause getClause() {
        return new ConsentClause(
                "v1.3",
                "Wyrażam zgodę na nagranie dźwięku podczas wizyty weterynaryjnej w celu "
                        + "przygotowania notatki klinicznej. Zostałem poinformowany o celach "
                        + "przetwarzania, odbiorcach, okresie przechowywania i przysługujących mi "
                        + "prawach wynikających z RODO. Nagranie i transkrypcja są przetwarzane "
                        + "lokalnie, bez przekazywania danych do chmury. Zgoda jest dobrowolna "
                        + "i można ją wycofać w każdej chwili.",
                List.of("GDPR/RODO Art. 13", "GDPR/RODO Art. 9(2)(h)", "GDPR/RODO Art. 7§3"));
    }
}
