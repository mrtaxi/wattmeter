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
    final boolean plugged;
    final boolean trusted;

    private SessionRow(long epochMs, int soc, double powerW,
                       boolean charging, boolean plugged, boolean trusted) {
        this.epochMs = epochMs;
        this.soc = soc;
        this.powerW = powerW;
        this.charging = charging;
        this.plugged = plugged;
        this.trusted = trusted;
    }

    /** True only for the 0.6.2+ header with the trailing trusted column. */
    static boolean hasTrustedHeader(String header) {
        if (header == null) return false;
        String[] v = header.split(",", -1);
        return v.length >= 11 && "trusted".equals(v[10].trim());
    }

    /**
     * Returns null for a short or malformed line.
     *
     * @param hasTrusted whether the file header has the trailing trusted
     *                   column; legacy ten-column files are trusted by default
     */
    static SessionRow parse(String line, boolean hasTrusted) {
        // -1 keeps a trailing empty trusted column, so it cannot look legacy.
        String[] v = line.split(",", -1);
        if (v.length < MIN_COLUMNS) return null;
        if (hasTrusted && v.length < 11) return null;
        try {
            long epochMs = Long.parseLong(v[1].trim());
            if (epochMs <= 0) return null;
            int soc = Integer.parseInt(v[2].trim());
            if (soc < 0 || soc > 100) return null;
            String chargingFlag = v[7].trim();
            String pluggedFlag = v[8].trim();
            if (!"0".equals(chargingFlag) && !"1".equals(chargingFlag)) return null;
            if (!"0".equals(pluggedFlag) && !"1".equals(pluggedFlag)) return null;
            boolean charging = "1".equals(chargingFlag);
            boolean plugged = "1".equals(pluggedFlag);
            double power = Double.parseDouble(v[9].trim());
            if (!Double.isFinite(power)) return null;
            double powerW = Math.abs(power);
            boolean trusted;
            if (hasTrusted) {
                String flag = v[10].trim();
                if (!"0".equals(flag) && !"1".equals(flag)) return null;
                trusted = "1".equals(flag);
            } else {
                // Old files predate the flag: keep their rows.
                trusted = true;
            }
            return new SessionRow(epochMs, soc, powerW, charging, plugged, trusted);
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
