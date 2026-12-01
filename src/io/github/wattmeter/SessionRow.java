package io.github.wattmeter;

/**
 * One parsed session CSV row.
 *
 * Plain Java on purpose: the CSV contract (column order, the trailing
 * `trusted` flag and its backward-compatible default) is tested without
 * Android or a device.
 *
 * Columns: {@code time_iso, epoch_ms, soc, voltage_mv, current_raw,
 * charge_uah, temp_c, charging, plugged, power_w[, trusted]}. Files written
 * before 0.6.2 have no {@code trusted} column and are treated as trusted.
 */
final class SessionRow implements Comparable<SessionRow> {

    static final int MIN_COLUMNS = 10;

    static final String HEADER = "time_iso,epoch_ms,soc,voltage_mv,current_raw,"
            + "charge_uah,temp_c,charging,plugged,power_w,trusted";

    final long epochMs;
    final int soc;
    /** Absolute value, as the charts and the diagnostics use it. */
    final double powerW;
    final boolean charging;
    final boolean trusted;

    private SessionRow(long epochMs, int soc, double powerW,
                       boolean charging, boolean trusted) {
        this.epochMs = epochMs;
        this.soc = soc;
        this.powerW = powerW;
        this.charging = charging;
        this.trusted = trusted;
    }

    /** Returns null for a short or malformed line, like the readers did. */
    static SessionRow parse(String line) {
        String[] v = line.split(",");
        if (v.length < MIN_COLUMNS) return null;
        try {
            long epochMs = Long.parseLong(v[1].trim());
            int soc = Integer.parseInt(v[2].trim());
            boolean charging = "1".equals(v[7].trim());
            double powerW = Math.abs(Double.parseDouble(v[9].trim()));
            // A missing flag means the file predates it: keep the old rows.
            boolean trusted = v.length < 11 || !"0".equals(v[10].trim());
            return new SessionRow(epochMs, soc, powerW, charging, trusted);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Stored sessions are ordered by wall clock before the series is built. */
    @Override
    public int compareTo(SessionRow other) {
        return Long.compare(epochMs, other.epochMs);
    }
}
