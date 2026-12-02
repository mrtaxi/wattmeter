package io.github.wattmeter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Rebuilds chart runs from parsed session rows.
 *
 * A run is a continuous physical mode block: every row of a charge block has
 * {@code plugged=true}, every row of a discharge block has {@code plugged=false}.
 * Session files are logging artifacts and are deliberately not run boundaries:
 * the service restarts while the cable state is unchanged must keep one run.
 *
 * Boundaries use all rows, including untrusted and implausible ones. The
 * trusted/plausible filter is applied only when the plotted points are built.
 */
final class RunBuilder {

    /** Only used for plugged runs: an unrecorded gap while still plugged. */
    static final long CHARGE_GAP_MS = 30L * 60_000L;
    static final int MIN_SOC_SPAN = 2;
    static final int MIN_POINTS = 2;

    static final class Row {
        final long epochMs;
        final int soc;
        final boolean charging;
        final boolean plugged;
        final boolean trusted;
        final double powerW;
        final String file;

        Row(long epochMs, int soc, boolean charging, boolean plugged,
            boolean trusted, double powerW, String file) {
            this.epochMs = epochMs;
            this.soc = soc;
            this.charging = charging;
            this.plugged = plugged;
            this.trusted = trusted;
            this.powerW = powerW;
            this.file = file;
        }
    }

    static final class Point {
        final long epochMs;
        final int soc;
        final float watts;

        Point(long epochMs, int soc, float watts) {
            this.epochMs = epochMs;
            this.soc = soc;
            this.watts = watts;
        }
    }

    static final class Result {
        final List<Point> points;
        final boolean plugged;
        final String lastFile;
        final long lastEpochMs;
        final long startEpochMs;

        Result(List<Point> points, boolean plugged, String lastFile,
               long lastEpochMs, long startEpochMs) {
            this.points = points;
            this.plugged = plugged;
            this.lastFile = lastFile;
            this.lastEpochMs = lastEpochMs;
            this.startEpochMs = startEpochMs;
        }

        static Result empty(boolean plugged) {
            return new Result(new ArrayList<Point>(), plugged, null, 0, 0);
        }
    }

    private RunBuilder() {
    }

    /**
     * @param fromMs only points at or after this time are plotted; boundaries
     *               still use every row, so a mode change just before the
     *               window is not lost
     */
    static Result build(List<Row> input, long fromMs, boolean plugged) {
        if (input == null || input.isEmpty()) return Result.empty(plugged);

        List<Row> rows = new ArrayList<>(input);
        Collections.sort(rows, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                return Long.compare(a.epochMs, b.epochMs);
            }
        });

        List<Result> candidates = new ArrayList<>();
        int i = 0;
        while (i < rows.size()) {
            boolean mode = rows.get(i).plugged;
            int j = i + 1;
            while (j < rows.size() && rows.get(j).plugged == mode) j++;
            if (mode == plugged) {
                if (mode) {
                    addChargeRuns(rows, i, j, fromMs, candidates);
                } else {
                    addDischargeRun(rows, i, j, fromMs, candidates);
                }
            }
            i = j;
        }

        Result bestMeaningful = null;
        Result bestAny = null;
        for (Result result : candidates) {
            if (result.points.size() < MIN_POINTS) continue;
            if (bestAny == null || result.lastEpochMs >= bestAny.lastEpochMs) {
                bestAny = result;
            }
            if (socSpan(result.points) >= MIN_SOC_SPAN) {
                if (bestMeaningful == null
                        || result.lastEpochMs >= bestMeaningful.lastEpochMs) {
                    bestMeaningful = result;
                }
            }
        }
        if (bestMeaningful != null) return bestMeaningful;
        if (bestAny != null) return bestAny;
        return Result.empty(plugged);
    }

    /** True only for a discharge run that is still being written to. */
    static boolean sameRunFile(boolean plugged, String lastFile, String activeFile) {
        return !plugged && lastFile != null && activeFile != null
                && lastFile.equals(activeFile);
    }

    static boolean liveExtends(long lastRunEpoch, long lastLiveEpoch) {
        return lastLiveEpoch > lastRunEpoch;
    }

    private static void addDischargeRun(List<Row> rows, int start, int end,
                                        long fromMs, List<Result> out) {
        List<Point> points = new ArrayList<>();
        for (int i = start; i < end; i++) {
            Row row = rows.get(i);
            if (row.trusted && row.epochMs >= fromMs
                    && PowerEngine.plausible(row.powerW)) {
                points.add(new Point(row.epochMs, row.soc, (float) row.powerW));
            }
        }
        if (points.isEmpty()) return;
        Row last = rows.get(end - 1);
        out.add(new Result(points, false, last.file, last.epochMs,
                points.get(0).epochMs));
    }

    /**
     * A plugged block may contain both charging rows and idle rows. A gap
     * longer than {@link #CHARGE_GAP_MS} means the service was not recording
     * while the cable stayed in (force-stop, reboot); split it so two real
     * charges are not merged. The charge chart plots only {@code charging=true}
     * rows, but the boundary scan uses every row of the block.
     */
    private static void addChargeRuns(List<Row> rows, int start, int end,
                                      long fromMs, List<Result> out) {
        int segmentStart = start;
        for (int i = start + 1; i < end; i++) {
            if (rows.get(i).epochMs - rows.get(i - 1).epochMs > CHARGE_GAP_MS) {
                addChargeRun(rows, segmentStart, i, fromMs, out);
                segmentStart = i;
            }
        }
        addChargeRun(rows, segmentStart, end, fromMs, out);
    }

    private static void addChargeRun(List<Row> rows, int start, int end,
                                     long fromMs, List<Result> out) {
        List<Point> points = new ArrayList<>();
        for (int i = start; i < end; i++) {
            Row row = rows.get(i);
            if (!row.charging) continue;
            if (row.trusted && row.epochMs >= fromMs
                    && PowerEngine.plausible(row.powerW)) {
                points.add(new Point(row.epochMs, row.soc, (float) row.powerW));
            }
        }
        if (points.isEmpty()) return;
        Row last = rows.get(end - 1);
        out.add(new Result(points, true, last.file, last.epochMs,
                points.get(0).epochMs));
    }

    private static int socSpan(List<Point> points) {
        if (points.isEmpty()) return 0;
        int lo = 100;
        int hi = 0;
        for (Point point : points) {
            lo = Math.min(lo, point.soc);
            hi = Math.max(hi, point.soc);
        }
        return hi - lo;
    }
}
