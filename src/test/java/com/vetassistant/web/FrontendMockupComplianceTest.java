package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FrontendMockupComplianceTest {
    @Test
    void shouldConfigureTailwindSourcesAndClassDarkMode() throws Exception {
        String input = Files.readString(Path.of("src/main/resources/static/css/input.css"));

        assertThat(input)
                .contains("@source \"../../../jte\"")
                .contains("@source \"../js\"")
                .contains("@custom-variant dark");
    }

    @Test
    void shouldProvideMockupLayoutLandmarksWithoutChangingCoreFlow() throws Exception {
        String dashboard = Files.readString(Path.of("src/main/jte/index.jte"));
        String room = Files.readString(Path.of("src/main/jte/rooms/room.jte"));
        String recording = Files.readString(Path.of("src/main/jte/rooms/recording.jte"));
        String review = Files.readString(Path.of("src/main/jte/rooms/review.jte"));

        assertThat(dashboard).contains("data-step-nav", "data-room-dashboard", "data-rooms-toggle");
        assertThat(dashboard).contains("@template.rooms.TabLeaseLockBanner(room.roomId(), false)");
        assertThat(room)
                .contains("data-step-nav", "species-tile", "tile-art", "data-consent-screen")
                .contains("screen-consent", "screen-recording", "screen-review");
        assertThat(recording)
                .contains("data-recording-screen", "transcript-stream", "data-param-tier")
                .contains("start-recording", "end-recording", "cancel-recording");
        assertThat(review)
                .contains("data-approval-banner", "data-soap-panel", "diagnosis-list")
                .contains("data-summary-mode-pill", "dictation-controls", "export-full-note");
    }
}
