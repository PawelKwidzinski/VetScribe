package com.vetassistant.asrorchestration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LexiconRepositoryTest {
    private LexiconRepository repository;

    @BeforeEach
    void setUp() throws IOException {
        repository = new LexiconRepository();
    }

    @Test
    void shouldLoadAllSixLexicons() {
        // AC-1: all required YAML resources are loaded into lookup structures.
        assertThat(repository.speciesRanges()).containsKey("species");
        assertThat(repository.parameterSynonyms()).containsKey("physicalExaminationDictionary");
        assertThat(repository.symptomLexicon()).containsKey("symptoms");
        assertThat(repository.srwSynonyms()).containsKey("diagnosisSynonyms");
        assertThat(repository.asrCorrections()).containsKey("corrections");
        assertThat(repository.whisperPrompts()).contains("Cerenia", "BAR", "QAR", "LAQ");
    }

    @Test
    void shouldConditionSpeciesNormsAndKeepOtherWide() {
        // AC-3: Dog/Cat conditioning is available and Other remains conservatively wide.
        assertThat(repository.speciesNorms(Species.Dog)).containsKey("rectalTempC");
        assertThat(repository.speciesNorms(Species.Cat)).containsKey("heartRateBpm");
        assertThat(repository.speciesNorms(Species.Other)).containsEntry("wideConservative", true);
    }

    @Test
    void shouldReturnReadOnlyLookupMaps() {
        // AC-3: callers cannot mutate the loaded lexicons.
        assertThatThrownBy(() -> repository.speciesRanges().put("unexpected", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> repository.speciesNorms(Species.Dog).put("unexpected", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldUseTerminologyAssetAsSource() throws IOException {
        // AC-2: generated prompts and corrections are traceable to the prepared asset.
        String asset =
                Files.readString(Path.of("assets/Baza Terminologii Weterynaryjnej dla ASR.txt"));
        for (String prompt : repository.whisperPrompts()) {
            assertThat(asset).contains(prompt);
        }
        assertThat(repository.asrCorrections().toString()).contains("maropitant", "serenia");
    }

    @Test
    void shouldRejectMissingLexicon() {
        // AC-1: missing resources fail explicitly instead of silently using substitutes.
        assertThatThrownBy(() -> new LexiconLoader().loadMap("lexicons/missing.yml"))
                .isInstanceOf(IOException.class);
    }
}
