package com.vetassistant.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RoomFlowTemplateTest {
    @Test
    void shouldProvideOrderedConsentRecordingAndReviewScreensWithoutDeferredControls()
            throws Exception {
        String room = Files.readString(Path.of("src/main/jte/rooms/room.jte"));
        String recording = Files.readString(Path.of("src/main/jte/rooms/recording.jte"));
        String review = Files.readString(Path.of("src/main/jte/rooms/review.jte"));
        String allTemplates = room + recording + review;

        assertThat(room)
                .contains("screen-consent", "screen-recording", "screen-review")
                .contains("Pies", "Kot", "Inne", "TabLeaseLockBanner");
        assertThat(recording)
                .contains("start-recording", "end-recording", "cancel-recording")
                .contains("type=\"range\"", "mic");
        assertThat(review).contains("dictation-controls", "export-full-note", "SOAP review");
        assertThat(allTemplates)
                .doesNotContain(
                        "RMS VU",
                        "self-test",
                        "interim-transcript",
                        "pause-recording",
                        "resume-recording",
                        "x-popover",
                        "VetMetrics.adjust");
    }

    @Test
    void shouldProvideZeroAuthDashboardCardsAndExplicitCollapsePersistence() throws Exception {
        String dashboard =
                Files.readString(Path.of("src/main/jte/index.jte"))
                        + Files.readString(Path.of("src/main/resources/static/js/dashboard.js"));

        assertThat(dashboard)
                .contains("Gabinet", "occupancy", "tab lease", "session", "synthesis")
                .contains("room.route()", "skryba.roomsCollapsed", "localStorage")
                .doesNotContain("$persist", "login", "account");
    }
}
