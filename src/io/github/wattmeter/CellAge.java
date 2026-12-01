package io.github.wattmeter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Age of a vendor cell sample from its dmesg timestamp.
 *
 * The shell output is parsed line by line, so the age must be computed only
 * after both `uptime` and `cells` have been seen, not when `cells` happens to
 * appear first.
 */
final class CellAge {

    /** dmesg prefixes the timestamp with padding spaces: `[ 9423.120514]`. */
    private static final Pattern TIMESTAMP =
            Pattern.compile("\\[\\s*(\\d+\\.\\d+)\\]");

    private CellAge() {
    }

    /** Returns the dmesg timestamp in seconds, or -1 when absent. */
    static double timestamp(String raw) {
        if (raw == null) return -1;
        Matcher m = TIMESTAMP.matcher(raw);
        if (!m.find()) return -1;
        try {
            return Double.parseDouble(m.group(1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * @param uptimeSec current `/proc/uptime` value, or a non-positive value
     *                  when unavailable
     * @param cellsTs   dmesg timestamp in the same uptime scale, or negative
     *                  when unavailable
     * @return age in seconds, or -1 when it cannot be determined
     */
    static long seconds(double uptimeSec, double cellsTs) {
        if (uptimeSec <= 0 || cellsTs < 0) return -1;
        double age = uptimeSec - cellsTs;
        return age <= 0 ? 0 : (long) age;
    }
}
