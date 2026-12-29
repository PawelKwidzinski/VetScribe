package com.vetassistant.dictionary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class DiagnosisCatalogLoaderTest {
    private final DiagnosisCatalogLoader loader = new DiagnosisCatalogLoader();

    @Test
    void shouldLoadCatalogIntoConcurrentMapWithAllFields() throws IOException {
        // AC-1/AC-2: the real asset loads with every SRW/VeNom field intact.
        DiagnosisCatalog catalog = loader.load(Path.of("assets/srw-vet-pl.csv"));

        assertThat(catalog.size()).isGreaterThanOrEqualTo(550);
        assertThat(catalog.entries()).isInstanceOf(ConcurrentHashMap.class);
        DiagnosisCatalogEntry entry = catalog.findBySrWCode("SRW-STO-001").orElseThrow();
        assertThat(entry.srwCode()).isEqualTo("SRW-STO-001");
        assertThat(entry.category()).isEqualTo("Stomatologia i choroby jamy ustnej");
        assertThat(entry.officialPolishName()).isEqualTo("Choroba przyzębia");
        assertThat(entry.latinName()).isEqualTo("Morbus periodontalis");
        assertThat(entry.veNomCode()).isEqualTo("Periodontal disease");
        assertThat(entry.species()).isEqualTo("Pies / Kot");
        assertThat(entry.diagnosticStatus()).isEqualTo("Ostateczne / Domniemane");
        assertThat(entry.estimatedPrevalence()).isEqualTo("Bardzo wysoka (>10%)");
        assertThat(catalog.findBySrWCode("SRW-GAS-001").orElseThrow().category())
                .isEqualTo("Gastroenterologia, wątroba i trzustka");
    }

    @Test
    void shouldLookupInLessThanHalfMillisecond() throws IOException {
        // AC-3: deterministic map lookup meets the latency budget.
        DiagnosisCatalog catalog = loader.load(Path.of("assets/srw-vet-pl.csv"));
        for (int i = 0; i < 1_000; i++) {
            catalog.findBySrWCode("SRW-STO-001");
        }
        long started = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            catalog.findBySrWCode("SRW-STO-001");
        }
        long averageNanos = (System.nanoTime() - started) / 10_000;

        assertThat(averageNanos).isLessThan(500_000);
    }

    @Test
    void shouldRejectUnknownIcdAndMalformedEntries() throws IOException {
        // AC-3: ICD-10 is unused and malformed input fails explicitly.
        DiagnosisCatalog catalog = loader.load(Path.of("assets/srw-vet-pl.csv"));
        assertThat(catalog.findBySrWCode("UNKNOWN")).isEmpty();
        assertThat(catalog.entries().keySet()).noneMatch(code -> code.contains("ICD"));

        Path tempRoot = Path.of("/tmp/opencode");
        Files.createDirectories(tempRoot);
        Path malformed = Files.createTempFile(tempRoot, "srw-malformed-", ".csv");
        Files.writeString(
                malformed,
                "Kod_SRW,Kategoria_Narządowa,Oficjalne_Rozpoznanie_Polskie,Miano_Łacińskie,Odpowiednik_VeNom_Code,Gatunek,Status_Diagnostyczny,Szacowana_Prewalencja\nBAD,only-two-fields\n");
        assertThatThrownBy(() -> loader.load(malformed))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("8 fields");
    }
}
