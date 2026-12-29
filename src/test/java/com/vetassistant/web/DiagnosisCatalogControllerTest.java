package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vetassistant.dictionary.DiagnosisCatalog;
import com.vetassistant.dictionary.DiagnosisCatalogEntry;
import com.vetassistant.dictionary.DiagnosisCatalogLoader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DiagnosisCatalogControllerTest {
    private DiagnosisCatalog catalog;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws IOException {
        catalog = new DiagnosisCatalogLoader().load(Path.of("assets/srw-vet-pl.csv"));
        mvc = MockMvcBuilders.standaloneSetup(new DiagnosisCatalogController(catalog)).build();
    }

    @Test
    void shouldReturnRequestedCatalogPage() throws Exception {
        // AC-1: boot-loaded SRW/VeNom entries are returned as a deterministic page.
        List<DiagnosisCatalogEntry> expected =
                catalog.entries().values().stream()
                        .sorted(Comparator.comparing(DiagnosisCatalogEntry::srwCode))
                        .toList();
        assertThat(catalog.size()).isGreaterThanOrEqualTo(550);

        mvc.perform(get("/api/diagnosis/catalog").param("page", "2").param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].srwCode").value(expected.get(2).srwCode()))
                .andExpect(
                        jsonPath("$.entries[0].officialPolishName")
                                .value(expected.get(2).officialPolishName()))
                .andExpect(jsonPath("$.entries[0].veNomCode").value(expected.get(2).veNomCode()))
                .andExpect(jsonPath("$.entries[1].srwCode").value(expected.get(3).srwCode()));
    }

    @Test
    void shouldRejectInvalidPagination() throws Exception {
        // AC-1: page and limit must honor the OpenAPI lower/upper bounds.
        mvc.perform(get("/api/diagnosis/catalog").param("page", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DIAGNOSIS_CATALOG_INVALID_PAGINATION"));
        mvc.perform(get("/api/diagnosis/catalog").param("limit", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DIAGNOSIS_CATALOG_INVALID_PAGINATION"));
    }

    @Test
    void shouldReturnCatalogEntryBySrWCode() throws Exception {
        // AC-2: deterministic lookup returns every grounded SRW/VeNom field.
        mvc.perform(get("/api/diagnosis/catalog/{srwCode}", "SRW-STO-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.srwCode").value("SRW-STO-001"))
                .andExpect(jsonPath("$.category").value("Stomatologia i choroby jamy ustnej"))
                .andExpect(jsonPath("$.officialPolishName").value("Choroba przyzębia"))
                .andExpect(jsonPath("$.latinName").value("Morbus periodontalis"))
                .andExpect(jsonPath("$.veNomCode").value("Periodontal disease"))
                .andExpect(jsonPath("$.species").value("Pies / Kot"))
                .andExpect(jsonPath("$.diagnosticStatus").value("Ostateczne / Domniemane"))
                .andExpect(jsonPath("$.estimatedPrevalence").value("Bardzo wysoka (>10%)"));
    }

    @Test
    void shouldReturnNotFoundForUnknownSrWCode() throws Exception {
        // AC-2: unknown SRW codes are not silently mapped to another diagnosis.
        mvc.perform(get("/api/diagnosis/catalog/{srwCode}", "UNKNOWN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DIAGNOSIS_CATALOG_ENTRY_NOT_FOUND"));
    }

    @Test
    void shouldRejectIcdCodeAsUnknown() throws Exception {
        // AC-3: ICD-10 is not a second diagnosis source.
        assertThat(catalog.entries().keySet()).noneMatch(code -> code.contains("ICD"));

        mvc.perform(get("/api/diagnosis/catalog/{srwCode}", "ICD-10-E11"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DIAGNOSIS_CATALOG_ENTRY_NOT_FOUND"));
    }
}
