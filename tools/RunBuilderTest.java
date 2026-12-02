package io.github.wattmeter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Offline check of the chart run boundaries in {@link RunBuilder}.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/PowerEngine.java \
 *       src/io/github/wattmeter/Snapshot.java \
 *       src/io/github/wattmeter/RunBuilder.java tools/RunBuilderTest.java
 *   java -cp tools/classes io.github.wattmeter.RunBuilderTest
 */
public final class RunBuilderTest {

    private static final long T = 1_700_000_000_000L;
    private static final long M = 60_000L;

    private static int failures;

    public static void main(String[] args) {
        fileChangeDoesNotSplitCharge();
        fileChangeDoesNotSplitDischarge();
        plugChangeSplits();
        untrustedPlugBoundarySplitsDischarge();
        pluggedNotChargingSplitsDischarge();
        chargeGapSplits();
        shortChargeGapDoesNotSplit();
        dozeGapDischargeDoesNotSplit();
        implausiblePowerIsNotPlotted();
        latestMeaningfulIsSelected();
        fallbackWhenNoMeaningful();
        emptyInputIsSafe();
        runWithOnlyUntrustedPointsIsNotSelected();
        chargePointsOnlyChargingRows();
        ageFilterKeepsOnlyRecentPoints();
        liveSameFileIsAllowed();
        liveDifferentFileIsRejected();
        liveChargeRunIsRejected();
        liveOlderPointIsRejected();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static RunBuilder.Row row(long epoch, int soc, boolean charging,
                                      boolean plugged) {
        return new RunBuilder.Row(epoch, soc, charging, plugged, true, 5.0, "a.csv");
    }

    private static RunBuilder.Row row(long epoch, int soc, boolean charging,
                                      boolean plugged, boolean trusted,
                                      double power, String file) {
        return new RunBuilder.Row(epoch, soc, charging, plugged, trusted, power, file);
    }

    private static RunBuilder.Result build(List<RunBuilder.Row> rows, boolean plugged) {
        return RunBuilder.build(rows, 0, plugged);
    }

    private static void fileChangeDoesNotSplitCharge() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true, true, 5, "a.csv"),
                row(T + M, 21, true, true, true, 5, "a.csv"),
                row(T + 2 * M, 22, true, true, true, 5, "b.csv"),
                row(T + 3 * M, 23, true, true, true, 5, "b.csv"));
        RunBuilder.Result r = build(rows, true);
        check("file charge points", 4, r.points.size());
        check("file charge start", T, r.startEpochMs);
        check("file charge last file", "b.csv", r.lastFile);
    }

    private static void fileChangeDoesNotSplitDischarge() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 80, false, false, true, 5, "a.csv"),
                row(T + M, 79, false, false, true, 5, "a.csv"),
                row(T + 2 * M, 78, false, false, true, 5, "b.csv"),
                row(T + 3 * M, 77, false, false, true, 5, "b.csv"));
        RunBuilder.Result r = build(rows, false);
        check("file discharge points", 4, r.points.size());
        check("file discharge start", T, r.startEpochMs);
        check("file discharge last file", "b.csv", r.lastFile);
    }

    private static void plugChangeSplits() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true),
                row(T + M, 22, true, true),
                row(T + 2 * M, 22, false, false),
                row(T + 3 * M, 20, false, false),
                row(T + 4 * M, 18, false, false),
                row(T + 5 * M, 18, true, true),
                row(T + 6 * M, 19, true, true),
                row(T + 7 * M, 20, true, true));
        RunBuilder.Result charge = build(rows, true);
        check("plug charge points", 3, charge.points.size());
        check("plug charge start", T + 5 * M, charge.startEpochMs);
        check("plug charge first soc", 18, charge.points.get(0).soc);
        check("plug charge last soc", 20, charge.points.get(2).soc);
        RunBuilder.Result discharge = build(rows, false);
        check("plug discharge points", 3, discharge.points.size());
        check("plug discharge first soc", 22, discharge.points.get(0).soc);
        check("plug discharge last soc", 18, discharge.points.get(2).soc);
    }

    private static void untrustedPlugBoundarySplitsDischarge() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 80, false, false),
                row(T + M, 79, false, false),
                row(T + 2 * M, 79, false, true, false, 5, "a.csv"),
                row(T + 3 * M, 79, false, false),
                row(T + 4 * M, 78, false, false),
                row(T + 5 * M, 77, false, false));
        RunBuilder.Result r = build(rows, false);
        check("untrusted boundary points", 3, r.points.size());
        check("untrusted boundary first soc", 79, r.points.get(0).soc);
        check("untrusted boundary last soc", 77, r.points.get(2).soc);
    }

    private static void pluggedNotChargingSplitsDischarge() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 80, false, false),
                row(T + M, 78, false, false),
                row(T + 2 * M, 78, false, true),
                row(T + 3 * M, 78, false, false),
                row(T + 4 * M, 76, false, false));
        RunBuilder.Result discharge = build(rows, false);
        check("idle boundary points", 2, discharge.points.size());
        check("idle boundary first soc", 78, discharge.points.get(0).soc);
        check("idle boundary last soc", 76, discharge.points.get(1).soc);
        RunBuilder.Result charge = build(rows, true);
        check("idle row is not a charge point", 0, charge.points.size());
    }

    private static void chargeGapSplits() {
        long gap = RunBuilder.CHARGE_GAP_MS;
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true),
                row(T + M, 22, true, true),
                row(T + M + gap + 1, 22, true, true),
                row(T + 2 * M + gap + 1, 24, true, true));
        RunBuilder.Result r = build(rows, true);
        check("charge gap points", 2, r.points.size());
        check("charge gap first soc", 22, r.points.get(0).soc);
        check("charge gap last soc", 24, r.points.get(1).soc);
        check("charge gap start", T + M + gap + 1, r.startEpochMs);
    }

    private static void shortChargeGapDoesNotSplit() {
        long gap = RunBuilder.CHARGE_GAP_MS - 1;
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true),
                row(T + M, 22, true, true),
                row(T + M + gap, 24, true, true));
        RunBuilder.Result r = build(rows, true);
        check("short charge gap points", 3, r.points.size());
        check("short charge gap start", T, r.startEpochMs);
    }

    private static void dozeGapDischargeDoesNotSplit() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 80, false, false),
                row(T + M, 79, false, false),
                row(T + 2 * 60 * M, 79, false, false),
                row(T + 2 * 60 * M + M, 78, false, false));
        RunBuilder.Result r = build(rows, false);
        check("doze gap points", 4, r.points.size());
        check("doze gap start", T, r.startEpochMs);
    }

    private static void implausiblePowerIsNotPlotted() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true, true, 5, "a.csv"),
                row(T + M, 21, true, true, true, 1000, "a.csv"),
                row(T + 2 * M, 22, true, true, true, 5, "a.csv"));
        RunBuilder.Result r = build(rows, true);
        check("implausible points", 2, r.points.size());
        check("implausible first soc", 20, r.points.get(0).soc);
        check("implausible last soc", 22, r.points.get(1).soc);
    }

    private static void latestMeaningfulIsSelected() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 10, true, true),
                row(T + M, 40, true, true),
                row(T + 2 * M, 40, false, false),
                row(T + 3 * M, 38, false, false),
                row(T + 4 * M, 50, true, true),
                row(T + 5 * M, 51, true, true));
        RunBuilder.Result r = build(rows, true);
        check("meaningful points", 2, r.points.size());
        check("meaningful start", T, r.startEpochMs);
        check("meaningful first soc", 10, r.points.get(0).soc);
    }

    private static void fallbackWhenNoMeaningful() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 50, true, true),
                row(T + M, 51, true, true));
        RunBuilder.Result r = build(rows, true);
        check("fallback points", 2, r.points.size());
        check("fallback start", T, r.startEpochMs);
    }

    private static void emptyInputIsSafe() {
        RunBuilder.Result r = build(new ArrayList<RunBuilder.Row>(), true);
        check("empty points", 0, r.points.size());
        check("empty last file", null, r.lastFile);
    }

    private static void runWithOnlyUntrustedPointsIsNotSelected() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 10, true, true),
                row(T + M, 20, true, true),
                row(T + 2 * M, 20, false, false),
                row(T + 3 * M, 18, false, false),
                row(T + 4 * M, 30, true, true, false, 5, "a.csv"),
                row(T + 5 * M, 40, true, true, false, 5, "a.csv"));
        RunBuilder.Result r = build(rows, true);
        check("untrusted-only points", 2, r.points.size());
        check("untrusted-only start", T, r.startEpochMs);
        check("untrusted-only first soc", 10, r.points.get(0).soc);
    }

    private static void chargePointsOnlyChargingRows() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true),
                row(T + M, 21, false, true),
                row(T + 2 * M, 22, true, true));
        RunBuilder.Result r = build(rows, true);
        check("idle row not plotted", 2, r.points.size());
        check("idle row first soc", 20, r.points.get(0).soc);
        check("idle row last soc", 22, r.points.get(1).soc);
    }

    private static void ageFilterKeepsOnlyRecentPoints() {
        List<RunBuilder.Row> rows = Arrays.asList(
                row(T, 20, true, true),
                row(T + M, 21, true, true),
                row(T + 2 * M, 22, true, true));
        RunBuilder.Result r = RunBuilder.build(rows, T + M, true);
        check("age filter points", 2, r.points.size());
        check("age filter start", T + M, r.startEpochMs);
        check("age filter first soc", 21, r.points.get(0).soc);
    }

    private static void liveSameFileIsAllowed() {
        check("live same file", true,
                RunBuilder.sameRunFile(false, "a.csv", "a.csv"));
        check("live extends", true, RunBuilder.liveExtends(1000, 2000));
    }

    private static void liveDifferentFileIsRejected() {
        check("live different file", false,
                RunBuilder.sameRunFile(false, "a.csv", "b.csv"));
    }

    private static void liveChargeRunIsRejected() {
        check("live charge run", false,
                RunBuilder.sameRunFile(true, "a.csv", "a.csv"));
    }

    private static void liveOlderPointIsRejected() {
        check("live older point", false, RunBuilder.liveExtends(2000, 1000));
        check("live equal point", false, RunBuilder.liveExtends(2000, 2000));
        check("live null active", false,
                RunBuilder.sameRunFile(false, "a.csv", null));
    }

    private static void check(String name, int expected, int actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, long expected, long actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, String expected, String actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        if (ok) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
