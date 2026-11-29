package io.github.wattmeter;

import java.util.ArrayList;
import java.util.List;

/**
 * In-memory discharge history for the chart. Never touches the disk: the
 * discharge curve is a live view, not an archive. Cleared on service start
 * and whenever the charger is plugged in.
 */
final class LiveDischarge {

    private static final int CAP = 5000;
    private static final List<SessionStore.Point> POINTS = new ArrayList<>();
    private static long startMs = -1;

    private LiveDischarge() {
    }

    static synchronized void clear() {
        POINTS.clear();
        startMs = -1;
    }

    static synchronized void add(long timeMs, int soc, float watts) {
        if (!PowerEngine.plausible(watts)) return;
        if (startMs < 0) startMs = timeMs;
        if (POINTS.size() >= CAP) POINTS.remove(0);
        POINTS.add(new SessionStore.Point((timeMs - startMs) / 60000.0, timeMs, soc, watts));
    }

    static synchronized List<SessionStore.Point> snapshot() {
        return new ArrayList<>(POINTS);
    }
}
