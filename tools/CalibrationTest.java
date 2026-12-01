package io.github.wattmeter;

/**
 * Offline checks of calibration direction, gauge jumps, first-sample trust and
 * the power of the sample that establishes a factor.
 *
 * Pure Java: no Android, no device access.
 */
public final class CalibrationTest {

    private static int failures;

    public static void main(String[] args) {
        firstDischargeCalibrationUsesNewFactor();
        firstChargeCalibrationUsesNewFactor();
        chargingRejectsFallingCounter();
        dischargeRejectsRisingCounter();
        dischargeRejectsGaugeReset();
        chargingRejectsLargeForwardJump();
        chargingAllowsSmallJitter();
        dischargeAllowsSmallJitter();
        restoredFactorThenScaleChangeResetsEma();
        rejectedWindowKeepsExistingFactor();
        missingCounterDoesNotCalibrate();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void firstDischargeCalibrationUsesNewFactor() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, -27_000, -54_000, -81_000, -108_000},
                4000, 2430, false);
        check("discharge calibrated", true, e.isCalibratedDischarging());
        check("discharge trusted", true, e.isTrusted());
        checkClose("discharge factor", 0.002, e.getFactorDischarging(), 1e-12);
        checkClose("discharge first power", -19.44, e.getPowerW(), 1e-6);
    }

    private static void firstChargeCalibrationUsesNewFactor() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, 27_000, 54_000, 81_000, 108_000},
                4300, 2430, true);
        check("charge calibrated", true, e.isCalibratedCharging());
        check("charge trusted", true, e.isTrusted());
        checkClose("charge factor", 0.002, e.getFactorCharging(), 1e-12);
        checkClose("charge first power", 20.898, e.getPowerW(), 1e-6);
    }

    private static void chargingRejectsFallingCounter() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, -27_000, -54_000, -81_000, -108_000},
                4300, 2430, true);
        check("charge falling counter rejected", false, e.isCalibratedCharging());
        checkClose("charge factor unchanged", PowerEngine.DEFAULT_CHARGING,
                e.getFactorCharging(), 1e-15);
    }

    private static void dischargeRejectsRisingCounter() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, 27_000, 54_000, 81_000, 108_000},
                4000, 2430, false);
        check("discharge rising counter rejected", false, e.isCalibratedDischarging());
        checkClose("discharge factor unchanged", PowerEngine.DEFAULT_DISCHARGING,
                e.getFactorDischarging(), 1e-15);
    }

    private static void dischargeRejectsGaugeReset() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, -27_000, -54_000, 200_000, 173_000},
                4000, 2430, false);
        check("discharge gauge reset rejected", false, e.isCalibratedDischarging());
    }

    private static void chargingRejectsLargeForwardJump() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, 27_000, 54_000, 300_000, 327_000},
                4300, 2430, true);
        check("charge forward jump rejected", false, e.isCalibratedCharging());
    }

    private static void chargingAllowsSmallJitter() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, 27_000, 53_999, 80_999, 108_000},
                4300, 2430, true);
        check("charge jitter calibrated", true, e.isCalibratedCharging());
        check("charge jitter trusted", true, e.isTrusted());
    }

    private static void dischargeAllowsSmallJitter() {
        PowerEngine e = new PowerEngine();
        add(e, new int[]{0, -27_000, -53_999, -80_999, -108_000},
                4000, 2430, false);
        check("discharge jitter calibrated", true, e.isCalibratedDischarging());
        check("discharge jitter trusted", true, e.isTrusted());
    }

    private static void restoredFactorThenScaleChangeResetsEma() {
        PowerEngine e = new PowerEngine();
        e.restore(0, 0.01, false, true);
        add(e, new int[]{0, -27_000, -54_000, -81_000, -108_000},
                4000, 2430, false);
        checkClose("restored factor recalibrated", 0.002,
                e.getFactorDischarging(), 1e-12);
        checkClose("restored factor EMA reset", -19.44, e.getPowerW(), 1e-6);
    }

    private static void rejectedWindowKeepsExistingFactor() {
        PowerEngine e = new PowerEngine();
        e.restore(0, 0.002, false, true);
        add(e, new int[]{0, -27_000, -54_000, 200_000, 173_000},
                4000, 2430, false);
        checkClose("rejected window keeps factor", 0.002,
                e.getFactorDischarging(), 1e-12);
        check("rejected window still calibrated", true,
                e.isCalibratedDischarging());
    }

    private static void missingCounterDoesNotCalibrate() {
        PowerEngine e = new PowerEngine();
        for (int i = 0; i < 5; i++) {
            e.add(new Snapshot(1_000_000 + i * 20_000L, 4000, 2430,
                    Integer.MIN_VALUE, 50, 250, false, false));
        }
        check("missing counter not calibrated", false, e.isCalibratedDischarging());
    }

    private static void add(PowerEngine e, int[] charges, int mv, int raw,
                            boolean charging) {
        for (int i = 0; i < charges.length; i++) {
            e.add(new Snapshot(1_000_000 + i * 20_000L, mv, raw,
                    charges[i], 50, 250, charging, charging));
        }
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }

    private static void checkClose(String name, double expected, double actual,
                                   double tolerance) {
        if (Math.abs(expected - actual) <= tolerance) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }
}
