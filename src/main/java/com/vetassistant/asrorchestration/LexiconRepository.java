package com.vetassistant.asrorchestration;

import com.vetassistant.session.rooms.Species;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Read-only lexicons used for ASR normalization and species-conditioned metrics. */
public class LexiconRepository {
    private final Map<String, Object> speciesRanges;
    private final Map<String, Object> parameterSynonyms;
    private final Map<String, Object> srwSynonyms;
    private final Map<String, Object> symptomLexicon;
    private final Map<String, Object> asrCorrections;
    private final List<String> whisperPrompts;

    public LexiconRepository() throws IOException {
        LexiconLoader loader = new LexiconLoader();
        speciesRanges = loader.loadMap("lexicons/species-ranges.yml");
        parameterSynonyms = loader.loadMap("lexicons/parameter-synonyms.yml");
        srwSynonyms = loader.loadMap("lexicons/srw-synonyms.yml");
        symptomLexicon = loader.loadMap("lexicons/symptom-lexicon.yml");
        asrCorrections = loader.loadMap("lexicons/asr-corrections.yml");
        whisperPrompts = loader.loadStringList("lexicons/whisper-prompts.yml", "terms");
    }

    public Map<String, Object> speciesRanges() {
        return speciesRanges;
    }

    public Map<String, Object> parameterSynonyms() {
        return parameterSynonyms;
    }

    public Map<String, Object> srwSynonyms() {
        return srwSynonyms;
    }

    public Map<String, Object> symptomLexicon() {
        return symptomLexicon;
    }

    public Map<String, Object> asrCorrections() {
        return asrCorrections;
    }

    public List<String> whisperPrompts() {
        return whisperPrompts;
    }

    public Map<String, Object> speciesNorms(Species species) {
        if (speciesRanges.get("species") instanceof Map<?, ?> speciesMap) {
            Object selected = speciesMap.get(species.name());
            if (selected instanceof Map<?, ?> norms) {
                return LexiconLoader.readOnlyMap(norms);
            }
        }
        throw new IllegalArgumentException("No species norms for " + species);
    }
}
