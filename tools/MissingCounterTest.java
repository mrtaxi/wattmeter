package io.github.wattmeter;

/**
 * Offline check that a missing CHARGE_COUNTER keeps the provisional power
 * visible but never enters the calibration window.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/Snapshot.java \
 *       src/io/github/wattmeter/PowerEngine.java tools/MissingCounterTest.java
 *   java -cp tools/classes io.github.wattmeter.MissingCounterTest
 */
public final class MissingCounterTest {

    private static int failures;

    public static void main(String[] args) {
        displayWorksWithoutCounter();
        counterSampleStartsFreshWindow();
        counterlessWindowIsEmpty();
    }

    private static void displayWorksWithoutCounter() {
        Snapshot s = sample(1000, 1000, Integer.MIN_VALUE);
        check("display valid", true, s.valid());
        check("no counter", false, s.hasChargeCounter());

        PowerEngine e = new PowerEngine();
        e.add(s);
        check("power shown", true, e.hasPower());
        check("provisional value", -0.8, e.getPowerW());
        check("not calibrated", false, e.isCalibrated());
        check("trusted default", true, e.isTrusted());
        check("empty window", 0L, e.getWindowSeconds());
    }

    private static void counterSampleStartsFreshWindow() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1000, 1000, Integer.MIN_VALUE));
        e.add(sample(2000, 2000, Integer.MIN_VALUE));
        check("still empty", 0L, e.getWindowSeconds());

        e.add(sample(3000, 3000, 1_000_000));
        check("counter enters window", 0L, e.getWindowSeconds());
        check("still not calibrated", false, e.isCalibrated());
    }

    private static void counterlessWindowIsEmpty() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1000, 1000, 1_000_000));
        e.add(sample(2000, 2000, Integer.MIN_VALUE));
        check("window cleared", 0L, e.getWindowSeconds());
        check("display continues", true, e.hasPower());
    }

    private static Snapshot sample(long epoch, long elapsed, int charge) {
        return new Snapshot(epoch, elapsed, 4000, 200_000, charge,
                50, 250, false, false);
    }

    private static void check(String name, boolean expected, boolean actual) {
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

    private static void check(String name, double expected, double actual) {
        if (Math.abs(expected - actual) < 1e-9) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected + " got " + actual);
        }
    }
}
