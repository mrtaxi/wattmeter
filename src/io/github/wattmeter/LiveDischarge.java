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
    private static long startElapsedMs = -1;

    private LiveDischarge() {
    }

    static synchronized void clear() {
        POINTS.clear();
        startElapsedMs = -1;
    }

    /**
     * @param elapsedMs monotonic uptime, used for the chart X axis
     * @param timeMs    wall-clock epoch, kept for merging with stored runs
     */
    static synchronized void add(long elapsedMs, long timeMs, int soc, float watts) {
        if (!PowerEngine.plausible(watts)) return;
        if (startElapsedMs < 0) startElapsedMs = elapsedMs;
        if (POINTS.size() >= CAP) POINTS.remove(0);
        POINTS.add(new SessionStore.Point(
                (elapsedMs - startElapsedMs) / 60000.0, timeMs, soc, watts));
    }

    static synchronized List<SessionStore.Point> snapshot() {
        return new ArrayList<>(POINTS);
    }
}
