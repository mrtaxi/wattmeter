package io.github.wattmeter;

import android.content.Context;

import java.util.List;

/** Android wrapper around the pure 24-hour timeline builder. */
final class DayTimeline {

    private DayTimeline() {
    }

    static List<DayTimelineBuilder.Segment> build(Context c, long nowMs) {
        return DayTimelineBuilder.build(SessionStore.dir(c), nowMs);
    }
}
