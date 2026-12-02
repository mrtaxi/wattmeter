package io.github.wattmeter;

/** Offline check of the history row height. Pure Java. */
public final class HistoryLayoutTest {

    private static int failures;

    public static void main(String[] args) {
        minimumWins();
        textWins();
        paddingIsAdded();
        fitGrowsToWidth();
        fitShrinksText();
        fitEmpty();
        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void minimumWins() {
        check("minimum", 28f, HistoryLayout.rowHeight(28, 14, 16, 8));
    }

    private static void textWins() {
        check("header", 48f, HistoryLayout.rowHeight(28, 40, 38, 8));
        check("cell", 46f, HistoryLayout.rowHeight(28, 38, 38, 8));
    }

    private static void paddingIsAdded() {
        check("padding", 30f, HistoryLayout.rowHeight(28, 20, 22, 8));
    }

    private static void fitGrowsToWidth() {
        HistoryLayout.Fit fit = HistoryLayout.fit(
                new float[]{100, 200}, 600);
        check("fit grow scale", 1f, fit.textScale);
        check("fit grow 0", 200f, fit.widths[0]);
        check("fit grow 1", 400f, fit.widths[1]);
    }

    private static void fitShrinksText() {
        HistoryLayout.Fit fit = HistoryLayout.fit(
                new float[]{400, 400}, 400);
        check("fit shrink scale", 0.5f, fit.textScale);
        check("fit shrink 0", 200f, fit.widths[0]);
        check("fit shrink 1", 200f, fit.widths[1]);
    }

    private static void fitEmpty() {
        HistoryLayout.Fit fit = HistoryLayout.fit(null, 400);
        check("fit null scale", 1f, fit.textScale);
        check("fit null width", 0, fit.widths.length);
        HistoryLayout.Fit zero = HistoryLayout.fit(new float[0], 0);
        check("fit zero scale", 1f, zero.textScale);
    }

    private static void check(String name, float expected, float actual) {
        if (Math.abs(expected - actual) < 1e-6) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
