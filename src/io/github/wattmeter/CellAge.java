package io.github.wattmeter;

/**
 * Age of a vendor cell sample from its dmesg timestamp.
 *
 * The shell output is parsed line by line, so the age must be computed only
 * after both `uptime` and `cells` have been seen, not when `cells` happens to
 * appear first.
 */
final class CellAge {

    private CellAge() {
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
