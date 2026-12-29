package com.vetassistant.notegeneration;

import com.vetassistant.session.rooms.SessionRepository;
import com.vetassistant.session.rooms.TranscriptRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers volatile note-generation services. */
@Configuration(proxyBeanMethods = false)
public class NoteGenerationConfiguration {
    @Bean
    SoapDraftRepository soapDraftRepository() {
        return new SoapDraftRepository();
    }

    @Bean
    SoapRegenerationService soapRegenerationService(
            SessionRepository sessionRepository,
            TranscriptRepository transcriptRepository,
            SoapDraftRepository draftRepository) {
        return new SoapRegenerationService(
                sessionRepository, transcriptRepository, draftRepository);
    }
}
