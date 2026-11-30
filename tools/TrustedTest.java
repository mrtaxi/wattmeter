package io.github.wattmeter;

/**
 * Offline check of PowerEngine.isTrusted(), including the 0.6.3 rule that the
 * unit-confirmed 1:1 microamp default is trusted on discharge only.
 *
 * Pure Java: no Android, no device access. Run from the repository root:
 *
 *   javac --release 8 -d tools/classes \
 *       src/io/github/wattmeter/Snapshot.java \
 *       src/io/github/wattmeter/PowerEngine.java tools/TrustedTest.java
 *   java -cp tools/classes io.github.wattmeter.TrustedTest
 */
public final class TrustedTest {

    private static int failures;

    public static void main(String[] args) {
        freshEngineHasNoTrustedSample();
        microampDischargeDefaultIsTrusted();
        microampChargeDefaultIsNotTrusted();
        calibratedChargeIsTrusted();
        milliampModesAreNotTrusted();
        modeSwitchDropsChargeTrust();
        sampleAboveThresholdConfirmsUnit();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void freshEngineHasNoTrustedSample() {
        PowerEngine e = new PowerEngine();
        check("fresh engine", false, e.isTrusted());
    }

    private static void microampDischargeDefaultIsTrusted() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4000, 200_000, 1_000_000, false, false));
        check("uA discharge default", true, e.isTrusted());
        check("uA unit detected", true, e.unitsKnown());
    }

    private static void microampChargeDefaultIsNotTrusted() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4300, -1_000_000, 1_000_000, true, true));
        check("uA charge default", false, e.isTrusted());
        check("uA charge unit detected", true, e.unitsKnown());
    }

    private static void calibratedChargeIsTrusted() {
        PowerEngine e = new PowerEngine();
        e.restore(PowerEngine.DEFAULT_UA, PowerEngine.DEFAULT_UA, true, false);
        e.add(sample(1_000_000, 4300, -1_000_000, 1_000_000, true, true));
        check("calibrated charge", true, e.isTrusted());
    }

    private static void milliampModesAreNotTrusted() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4300, -2_000, 1_000_000, true, true));
        check("mA charge default", false, e.isTrusted());

        PowerEngine d = new PowerEngine();
        d.add(sample(1_000_000, 4000, 2_000, 1_000_000, false, false));
        check("mA discharge default", false, d.isTrusted());
    }

    private static void modeSwitchDropsChargeTrust() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4000, 200_000, 1_000_000, false, false));
        check("uA discharge before switch", true, e.isTrusted());
        e.add(sample(1_005_000, 4300, -1_000_000, 1_000_000, true, true));
        check("uA charge after switch", false, e.isTrusted());
    }

    private static void sampleAboveThresholdConfirmsUnit() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4000, 20_000, 1_000_000, false, false));
        check("at threshold", false, e.unitsKnown());
        e.add(sample(1_005_000, 4000, 20_001, 1_000_000, false, false));
        check("above threshold", true, e.unitsKnown());
        check("uA discharge after threshold", true, e.isTrusted());
    }

    private static Snapshot sample(long ms, int mv, int raw, int charge,
                                   boolean charging, boolean plugged) {
        return new Snapshot(ms, mv, raw, charge, 50, 250, charging, plugged);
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
