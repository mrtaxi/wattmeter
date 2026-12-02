package io.github.wattmeter;

/** Offline check of the Now-tab row formatting. Pure Java. */
public final class NowRowsTest {

    private static int failures;

    public static void main(String[] args) {
        alignedRow();
        stackedRow();
        emptyValue();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void alignedRow() {
        StringBuilder sb = new StringBuilder();
        NowRows.append(sb, "a", "b", false);
        check("aligned row", "a" + spaces(13) + "b\n", sb.toString());
    }

    private static void stackedRow() {
        StringBuilder sb = new StringBuilder();
        NowRows.append(sb, "a", "b", true);
        check("stacked row", "a\nb\n", sb.toString());
    }

    private static void emptyValue() {
        StringBuilder sb = new StringBuilder();
        NowRows.append(sb, "a", "", false);
        check("empty value", "a" + spaces(13) + "\n", sb.toString());
    }

    private static String spaces(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) sb.append(' ');
        return sb.toString();
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual.replace("\n", "\\n"));
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected "
                    + expected.replace("\n", "\\n") + " got "
                    + actual.replace("\n", "\\n"));
        }
    }
}
