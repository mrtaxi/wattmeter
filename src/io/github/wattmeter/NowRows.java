package io.github.wattmeter;

/** Formats the Now-tab label/value rows. Pure Java, testable. */
final class NowRows {

    private NowRows() {
    }

    /**
     * At normal font scale the label and value share one aligned line. At a
     * large font scale the value goes on its own line, so long localized
     * labels and values do not collide or wrap mid-column.
     */
    static void append(StringBuilder sb, String label, String value, boolean stacked) {
        if (stacked) {
            sb.append(label).append('\n').append(value).append('\n');
        } else {
            sb.append(String.format("%-13s %s%n", label, value));
        }
    }
}
