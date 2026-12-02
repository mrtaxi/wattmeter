package io.github.wattmeter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Offline check of the session CSV contract in {@link SessionRow}.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/SessionRow.java tools/SessionRowTest.java
 *   java -cp tools/classes io.github.wattmeter.SessionRowTest
 *
 * With {@code tools/TrustedTest.java} in the same javac call both tests share
 * one output directory.
 */
public final class SessionRowTest {

    private static int failures;

    public static void main(String[] args) {
        tenColumnsAreTrusted();
        flagOneIsTrusted();
        flagZeroIsNotTrusted();
        extraColumnsUseTheFlag();
        negativePowerIsAbsolute();
        shortLineIsRejected();
        malformedEpochIsRejected();
        malformedPowerIsRejected();
        whitespaceIsTrimmed();
        rowsSortByEpoch();
        headerHasElevenColumns();
        headersAreDetected();
        emptyTrustedIsRejected();
        badChargingFlagIsRejected();
        badPluggedFlagIsRejected();
        pluggedFlagIsParsed();
        badSocIsRejected();
        nonFinitePowerIsRejected();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    /** A complete 0.6.2 row without the trusted flag, plus an optional suffix. */
    private static String row(String suffix) {
        return "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,1,1,50.00" + suffix;
    }

    private static void tenColumnsAreTrusted() {
        SessionRow r = SessionRow.parse(row(""), false);
        check("10 columns parsed", true, r != null);
        if (r == null) return;
        check("10 columns trusted", true, r.trusted);
        check("10 columns charging", true, r.charging);
        check("10 columns plugged", true, r.plugged);
        check("10 columns epoch", 1000L, r.epochMs);
        check("10 columns soc", 50, r.soc);
        check("10 columns power", 50.0, r.powerW);
    }

    private static void flagOneIsTrusted() {
        SessionRow r = SessionRow.parse(row(",1"), true);
        check("trusted=1", true, r != null && r.trusted);
    }

    private static void flagZeroIsNotTrusted() {
        SessionRow r = SessionRow.parse(row(",0"), true);
        check("trusted=0", true, r != null && !r.trusted);
    }

    private static void extraColumnsUseTheFlag() {
        SessionRow zero = SessionRow.parse(row(",0,extra"), true);
        SessionRow one = SessionRow.parse(row(",1,extra"), true);
        check("extra columns, trusted=0", true, zero != null && !zero.trusted);
        check("extra columns, trusted=1", true, one != null && one.trusted);
    }

    private static void negativePowerIsAbsolute() {
        SessionRow r = SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,0,0,-12.50,1", true);
        check("negative power is absolute", 12.5, r == null ? -1 : r.powerW);
    }

    private static void shortLineIsRejected() {
        check("short line", true, SessionRow.parse("a,b,c", false) == null);
    }

    private static void malformedEpochIsRejected() {
        check("bad epoch", true,
                SessionRow.parse("x,not-a-number,50,4000,2000,1000000,30.0,1,1,50.00,1", true) == null);
    }

    private static void malformedPowerIsRejected() {
        check("bad power", true,
                SessionRow.parse("2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,1,1,-,1", true) == null);
    }

    private static void whitespaceIsTrimmed() {
        SessionRow r = SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0, 1 ,1,50.00, 1 ", true);
        check("trimmed flag", true, r != null && r.trusted && r.charging);
    }

    private static void rowsSortByEpoch() {
        List<SessionRow> rows = new ArrayList<>();
        rows.add(SessionRow.parse(rowAt(3000), true));
        rows.add(SessionRow.parse(rowAt(1000), true));
        rows.add(SessionRow.parse(rowAt(2000), true));
        check("sort rows parsed", true,
                rows.get(0) != null && rows.get(1) != null && rows.get(2) != null);
        Collections.sort(rows);
        check("sort first epoch", 1000L, rows.get(0).epochMs);
        check("sort last epoch", 3000L, rows.get(2).epochMs);
    }

    private static String rowAt(long epoch) {
        return "2026-11-30T10:00:00," + epoch
                + ",50,4000,2000,1000000,30.0,1,1,50.00,1";
    }

    private static void headerHasElevenColumns() {
        check("header columns", 11, SessionRow.HEADER.split(",", -1).length);
    }

    private static void headersAreDetected() {
        check("new header", true, SessionRow.hasTrustedHeader(SessionRow.HEADER));
        check("legacy header", false, SessionRow.hasTrustedHeader(
                "time_iso,epoch_ms,soc,voltage_mv,current_raw,charge_uah,"
                        + "temp_c,charging,plugged,power_w"));
    }

    private static void emptyTrustedIsRejected() {
        check("empty trusted", true,
                SessionRow.parse(row("") + ",", true) == null);
    }

    private static void badChargingFlagIsRejected() {
        check("bad charging", true, SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,2,1,50.00,1",
                true) == null);
    }

    private static void badPluggedFlagIsRejected() {
        check("bad plugged", true, SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,1,2,50.00,1",
                true) == null);
    }

    private static void pluggedFlagIsParsed() {
        SessionRow r = SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,1,0,50.00,1",
                true);
        check("plugged=0 parsed", true, r != null);
        if (r == null) return;
        check("plugged=0 value", false, r.plugged);
        check("plugged=0 charging", true, r.charging);
    }

    private static void badSocIsRejected() {
        check("bad soc", true, SessionRow.parse(
                "2026-11-30T10:00:00,1000,101,4000,2000,1000000,30.0,1,1,50.00,1",
                true) == null);
    }

    private static void nonFinitePowerIsRejected() {
        check("nan power", true, SessionRow.parse(
                "2026-11-30T10:00:00,1000,50,4000,2000,1000000,30.0,1,1,NaN,1",
                true) == null);
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, int expected, int actual) {
        check(name, expected == actual);
    }

    private static void check(String name, long expected, long actual) {
        check(name, expected == actual);
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) < 1e-9) {
            System.out.println("PASS " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            System.out.println("PASS " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
