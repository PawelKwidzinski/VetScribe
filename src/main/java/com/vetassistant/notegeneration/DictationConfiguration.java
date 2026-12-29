package com.vetassistant.notegeneration;

import com.vetassistant.asrorchestration.AsrTranscriptStore;
import com.vetassistant.asrorchestration.LexiconRepository;
import com.vetassistant.asrorchestration.WhisperSidecar;
import com.vetassistant.session.rooms.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers clinician dictation transcription services. */
@Configuration(proxyBeanMethods = false)
public class DictationConfiguration {
    @Bean
    DictationService dictationService(
            SessionRepository sessionRepository,
            AsrTranscriptStore transcriptStore,
            SoapDraftRepository draftRepository,
            WhisperSidecar whisperSidecar,
            LexiconRepository lexicons) {
        return new DictationService(
                sessionRepository, transcriptStore, draftRepository, whisperSidecar, lexicons);
    }
}
