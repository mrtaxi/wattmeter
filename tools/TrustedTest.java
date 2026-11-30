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
        calibratedDischargeIsTrusted();
        realDischargeCalibrationIsTrusted();
        milliampModesAreNotTrusted();
        milliampCalibrationDoesNotConfirmUnit();
        microampChargeCalibrationKeepsDischargeTrusted();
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

    private static void calibratedDischargeIsTrusted() {
        PowerEngine e = new PowerEngine();
        // A realistic milliamp factor, not the microamp default.
        e.restore(PowerEngine.DEFAULT_UA, 0.002, false, true);
        e.add(sample(1_000_000, 4000, 2_430, 1_000_000, false, false));
        check("restored discharge calibration", true, e.isTrusted());
    }

    private static void realDischargeCalibrationIsTrusted() {
        PowerEngine e = new PowerEngine();
        calibrate(e, 2_430, -27_000, false);
        check("mA discharge calibrated", true, e.isCalibratedDischarging());
        check("mA discharge did not calibrate charging", false,
                e.isCalibratedCharging());
        check("mA discharge trusted after real calibration", true, e.isTrusted());
    }

    private static void milliampModesAreNotTrusted() {
        PowerEngine e = new PowerEngine();
        e.add(sample(1_000_000, 4300, -2_000, 1_000_000, true, true));
        check("mA charge default", false, e.isTrusted());

        PowerEngine d = new PowerEngine();
        d.add(sample(1_000_000, 4000, 2_000, 1_000_000, false, false));
        check("mA discharge default", false, d.isTrusted());
    }

    /**
     * The regression that 0.6.2 fixed: a real calibration used to confirm the
     * unit, which then trusted the milliamp default for the other mode.
     */
    private static void milliampCalibrationDoesNotConfirmUnit() {
        PowerEngine e = new PowerEngine();
        calibrate(e, 2_430, 27_000, true);
        check("mA charge calibrated", true, e.isCalibratedCharging());
        check("mA unit not confirmed by calibration", false, e.unitsKnown());
        e.add(sample(1_200_000, 4400, 300, 108_000, false, false));
        check("mA discharge after charge calibration", false, e.isTrusted());
    }

    private static void microampChargeCalibrationKeepsDischargeTrusted() {
        PowerEngine e = new PowerEngine();
        calibrate(e, 996_000, 5_533, true);
        check("uA charge calibrated", true, e.isCalibratedCharging());
        check("uA discharge still uncalibrated", false, e.isCalibratedDischarging());
        e.add(sample(1_200_000, 4000, 51_400, 1_200_000, false, false));
        check("uA discharge after charge calibration", true, e.isTrusted());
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

    /** Five samples over 80 s, enough for recalibrate() to fill its window. */
    private static void calibrate(PowerEngine e, int raw, int chargeStep,
                                  boolean charging) {
        for (int i = 0; i <= 4; i++) {
            e.add(sample(1_000_000 + i * 20_000L, 4300, raw,
                    i * chargeStep, charging, charging));
        }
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
