package com.vetassistant.asrorchestration;

import java.util.List;

/** Volatile transcript response containing ordered segments for one session. */
public record TranscriptSegmentList(List<TranscriptSegment> segments) {
    public TranscriptSegmentList {
        segments = List.copyOf(segments);
    }
}
