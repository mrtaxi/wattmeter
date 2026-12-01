package io.github.wattmeter;

/**
 * Offline check that PowerEngine uses monotonic elapsed time, not the wall
 * clock, for EMA, windows and calibration.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/Snapshot.java \
 *       src/io/github/wattmeter/PowerEngine.java tools/ClockRollbackTest.java
 *   java -cp tools/classes io.github.wattmeter.ClockRollbackTest
 */
public final class ClockRollbackTest {

    private static int failures;

    public static void main(String[] args) {
        windowUsesElapsedTime();
        calibrationUsesElapsedTime();
        zeroElapsedStillCountsAsSample();
        legacyConstructorFallsBackToWallClock();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void windowUsesElapsedTime() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 10_000, 200_000, 1_000_000, false));
        // Wall clock moves 100 s back, elapsed time moves 2 s forward.
        e.add(sample(900_000, 12_000, 200_000, 1_000_000, false));
        check("window uses elapsed", 2L, e.getWindowSeconds());
        check("sample after rollback is trusted", true, e.isTrusted());
    }

    private static void calibrationUsesElapsedTime() {
        PowerEngine e = new PowerEngine();
        for (int i = 0; i <= 4; i++) {
            // Wall clock goes backwards; elapsed time advances 20 s per sample.
            long epoch = 1_000_000L - i * 20_000L;
            long elapsed = 10_000L + i * 20_000L;
            e.add(new Snapshot(epoch, elapsed, 4300, 2_430, i * 27_000,
                    50, 250, true, true));
        }
        check("calibrated despite rollback", true, e.isCalibratedCharging());
        check("factor from elapsed window", 0.002, e.getFactorCharging());
        check("elapsed window span", 80L, e.getWindowSeconds());
    }

    private static void zeroElapsedStillCountsAsSample() {
        PowerEngine e = new PowerEngine();
        check("fresh engine not calibrated", false, e.isCalibrated());
        e.add(sample(5, 0, 200_000, 1_000_000, false));
        check("zero elapsed still a sample", true, e.isTrusted());
        check("zero elapsed not calibrated", false, e.isCalibrated());
    }

    private static void legacyConstructorFallsBackToWallClock() {
        Snapshot old = new Snapshot(1234, 4000, 1000, 1_000_000, 50, 250,
                false, false);
        check("legacy elapsed", 1234L, old.elapsedMs);
        check("legacy time", 1234L, old.timeMs);
        Snapshot modern = new Snapshot(1234, 5678, 4000, 1000, 1_000_000,
                50, 250, false, false);
        check("monotonic elapsed preserved", 5678L, modern.elapsedMs);
        check("epoch preserved", 1234L, modern.timeMs);
    }

    private static Snapshot sample(long epoch, long elapsed, int raw,
                                   int charge, boolean charging) {
        return new Snapshot(epoch, elapsed, 4000, raw, charge,
                50, 250, charging, charging);
    }

    private static void check(String name, long expected, long actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) < 1e-9) {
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
}
