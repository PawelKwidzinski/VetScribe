package com.vetassistant.scaffold;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class ModuleStructureTest {
    @Test
    void shouldProvideModularMonolithModuleStubs() {
        // AC-3: every planned module has a loadable package stub.
        String[] moduleClasses = {
            "com.vetassistant.web.WebModule",
            "com.vetassistant.consent.ConsentModule",
            "com.vetassistant.audioingest.AudioIngestModule",
            "com.vetassistant.asrorchestration.ASROrchestrationModule",
            "com.vetassistant.notegeneration.NoteGenerationModule",
            "com.vetassistant.metrics.MetricsModule",
            "com.vetassistant.dictionary.DictionaryModule",
            "com.vetassistant.session.rooms.RoomsModule",
            "com.vetassistant.privacy.PrivacyModule",
            "com.vetassistant.config.tls.TlsModule"
        };

        for (String moduleClass : moduleClasses) {
            assertThatCode(() -> Class.forName(moduleClass))
                    .as("module stub %s", moduleClass)
                    .doesNotThrowAnyException();
        }
    }
}
