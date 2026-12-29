package com.vetassistant.audioingest;

import com.vetassistant.session.rooms.RoomAudioRingBufferRegistry;
import com.vetassistant.session.rooms.SessionBufferRegistry;
import com.vetassistant.session.rooms.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers PCM ingestion services. */
@Configuration(proxyBeanMethods = false)
public class AudioIngestConfiguration {
    @Bean
    AudioIngestService audioIngestService(
            SessionRepository repository,
            RoomAudioRingBufferRegistry rooms,
            SessionBufferRegistry bufferRegistry) {
        return new AudioIngestService(repository, rooms, bufferRegistry);
    }
}
