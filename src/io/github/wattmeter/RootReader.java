package io.github.wattmeter;

import android.content.Context;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reads vendor-only values through one `su` call: state of health, real
 * full-charge capacity, cycle count, VOOC state and bus voltage.
 *
 * Everything here is optional. If root is absent or denied, read() returns
 * a Vendor with ok=false and the app silently falls back to the public API.
 */
final class RootReader {

    static final String OP = "/sys/class/oplus_chg";
    static final String PS = "/sys/class/power_supply";

    private static final long QUICK_TIMEOUT_MS = 2500;
    private static final long INTERACTIVE_TIMEOUT_MS = 30000;
    private static final long READ_TIMEOUT_MS = 5000;
    private static final int MAX_OUTPUT_BYTES = 64 * 1024;
    private static final int MAX_OUTPUT_LINES = 500;

    static final class Vendor {
        boolean ok;
        int soh = -1;
        int fcc = -1;
        int design = -1;
        int cycles = -1;
        int vooc = -1;
        int fastType = -1;
        int busMv = -1;
        int chargerMv = -1;
        int qmax1 = -1;
        int qmax2 = -1;
        int cell1Mv = -1;
        int cell2Mv = -1;
        int bccCurrentMa = -1;
        int bccTempTenths = -1;
        int bccCell1Mv = -1;
        int bccCell2Mv = -1;
        int rmMah = -1;
        int chargeType = -1;
        String logHead;
        String logContent;
        String cellsLine;
        long ageSec = -1;
        double uptimeSec = -1;
        double cellsTs = -1;
        String error;

        int displayCell1Mv() {
            return bccCell1Mv > 0 ? bccCell1Mv : cell1Mv;
        }

        int displayCell2Mv() {
            return bccCell2Mv > 0 ? bccCell2Mv : cell2Mv;
        }
    }

    private RootReader() {
    }

    static Vendor read() {
        Vendor v = new Vendor();
        String script = ""
                + "echo soh=$(cat " + OP + "/battery/battery_soh 2>/dev/null);"
                + "echo fcc=$(cat " + OP + "/battery/battery_fcc 2>/dev/null);"
                + "echo design=$(cat " + OP + "/battery/design_capacity 2>/dev/null);"
                + "echo cycles=$(cat " + OP + "/battery/battery_cc 2>/dev/null);"
                + "echo vooc=$(cat " + OP + "/battery/voocchg_ing 2>/dev/null);"
                + "echo fast=$(cat " + OP + "/usb/fast_chg_type 2>/dev/null);"
                + "echo bus=$(cat " + PS + "/usb/voltage_now 2>/dev/null);"
                + "echo charger=$(/system/bin/dumpsys battery 2>/dev/null"
                + " | grep -m1 'Charger voltage' | tr -dc '0-9');"
                + "echo cells=$(dmesg 2>/dev/null"
                + " | grep 'bq28z610_get_battery_bcc_parameters :' | tail -1);"
                + "echo bcc=$(cat " + OP + "/battery/bcc_parms 2>/dev/null);"
                + "echo rm=$(cat " + OP + "/battery/battery_rm 2>/dev/null);"
                + "echo log_head=$(cat " + OP + "/battery/battery_log_head 2>/dev/null);"
                + "echo log_content=$(cat " + OP + "/battery/battery_log_content 2>/dev/null);"
                + "echo uptime=$(cut -d' ' -f1 /proc/uptime 2>/dev/null);";

        List<String> out;
        try {
            out = exec(script);
        } catch (Throwable t) {
            v.error = String.valueOf(t);
            return v;
        }
        if (out.isEmpty()) {
            v.error = "no output from su";
            return v;
        }

        for (String line : out) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).trim();
            String val = line.substring(eq + 1).trim();
            int n = parseInt(val);
            switch (key) {
                case "soh": v.soh = n; break;
                case "fcc": v.fcc = n; break;
                case "design": v.design = n; break;
                case "cycles": v.cycles = n; break;
                case "vooc": v.vooc = n; break;
                case "fast": v.fastType = n; break;
                case "bus": v.busMv = n / 1000; break;
                case "charger": v.chargerMv = n; break;
                case "uptime": v.uptimeSec = parseDouble(val); break;
                case "cells":
                    v.cellsLine = val;
                    parseCells(v, val);
                    break;
                case "bcc": parseBcc(v, val); break;
                case "rm": v.rmMah = n; break;
                case "log_head": v.logHead = val; break;
                case "log_content": v.logContent = val; break;
                default: break;
            }
        }
        // `cells` may be printed before `uptime`; compute the age only after
        // the whole output has been parsed.
        v.ageSec = CellAge.seconds(v.uptimeSec, v.cellsTs);
        parseBatteryLog(v);
        v.ok = v.soh > 0 || v.fcc > 0;
        if (!v.ok) v.error = "no vendor values";
        return v;
    }

    static boolean canRoot() {
        return canRoot(QUICK_TIMEOUT_MS);
    }

    /**
     * Interactive check from Settings: the first request can leave a Magisk
     * prompt on screen, so it gets a longer deadline than the background paths.
     */
    static boolean canRootInteractive() {
        return canRoot(INTERACTIVE_TIMEOUT_MS);
    }

    private static boolean canRoot(long timeoutMs) {
        try {
            List<String> out = exec("id", timeoutMs);
            for (String line : out) {
                if (line.contains("uid=0")) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    static void startService(Context c) {
        try {
            exec("/system/bin/am start-foreground-service -n " + c.getPackageName()
                    + "/.MonitorService", QUICK_TIMEOUT_MS);
        } catch (Exception ignored) {
        }
    }

    /**
     * Starts a vendor activity that is guarded by a signature permission.
     * OPLUS autostart screens accept only system callers, but uid 0 passes.
     */
    static boolean openActivity(String pkg, String cls) {
        try {
            List<String> out = exec("/system/bin/am start -n " + pkg + "/" + cls,
                    QUICK_TIMEOUT_MS);
            for (String line : out) {
                if (line.contains("Starting:")) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /**
     * Raw battery/charger files from an allowlist for a support report.
     * Deliberately avoids uevent and dmesg, which may contain a battery serial
     * number. The optional raw dmesg line is exposed separately as
     * {@link Vendor#cellsLine}.
     */
    static String rawDiagnostics() {
        String script = ""
                + "echo '[battery]';"
                + "for f in current_now voltage_now charge_counter charge_full"
                + " charge_full_design cycle_count status temp technology health; do "
                + "printf '%s=' \"$f\";"
                + "cat " + PS + "/battery/$f 2>/dev/null || echo n/a; done;"
                + "echo '[usb]';"
                + "for f in voltage_now current_now online voltage_max; do "
                + "printf '%s=' \"$f\";"
                + "cat " + PS + "/usb/$f 2>/dev/null || echo n/a; done;"
                + "echo '[oplus]';"
                + "for f in battery_soh battery_fcc design_capacity battery_cc voocchg_ing; do "
                + "printf '%s=' \"$f\";"
                + "cat " + OP + "/battery/$f 2>/dev/null || echo n/a; done;";
        try {
            return String.join("\n", exec(script));
        } catch (Exception e) {
            return "root diagnostics unavailable: " + e;
        }
    }

    private static List<String> exec(String script) throws Exception {
        return exec(script, READ_TIMEOUT_MS);
    }

    private static List<String> exec(String script, long timeoutMs) throws Exception {
        String[] candidates = {"su", "/system/bin/su", "/debug_ramdisk/su", "/system/xbin/su"};
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        Exception last = null;
        for (String su : candidates) {
            long remaining = (deadline - System.nanoTime()) / 1_000_000L;
            if (remaining <= 0) break;
            try {
                CommandRunner.Result r = CommandRunner.run(
                        Arrays.asList(su, "-c", script), remaining,
                        MAX_OUTPUT_BYTES, MAX_OUTPUT_LINES);
                if (r.timedOut) {
                    last = new IOException("su timeout");
                    break;
                }
                if (r.exitCode != 0) {
                    last = new IOException("su exit " + r.exitCode);
                    continue;
                }
                if (!r.lines.isEmpty()) return r.lines;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                last = e;
                break;
            } catch (Exception e) {
                last = e;
            }
        }
        if (last != null) throw last;
        return new ArrayList<>();
    }

    private static int parseInt(String s) {
        if (s == null || s.isEmpty()) return -1;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static double parseDouble(String s) {
        if (s == null || s.isEmpty()) return -1;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void parseBcc(Vendor v, String raw) {
        String[] f = raw.split(",", -1);
        if (f.length < 19) return;
        int c1 = parseInt(f[6].trim());
        int c2 = parseInt(f[11].trim());
        int current = parseInt(f[8].trim());
        int temp = parseInt(f[7].trim());
        if (c1 >= 2200 && c1 <= 4800) v.bccCell1Mv = c1;
        if (c2 >= 2200 && c2 <= 4800) v.bccCell2Mv = c2;
        if (Math.abs(current) <= 30000) v.bccCurrentMa = current;
        if (temp >= -400 && temp <= 1000) v.bccTempTenths = temp;
    }

    private static void parseBatteryLog(Vendor v) {
        if (v.logHead == null || v.logContent == null) return;
        String[] head = v.logHead.split(",", -1);
        String[] values = v.logContent.split(",", -1);
        for (int i = 0; i < head.length && i < values.length; i++) {
            if (!"charge_type".equals(head[i].trim())) continue;
            v.chargeType = parseInt(values[i].trim());
            return;
        }
    }

    private static void parseCells(Vendor v, String raw) {
        if (raw == null || raw.isEmpty()) return;
        v.qmax1 = matchInt(raw, "qmax_1\\[(\\d+)\\]");
        v.qmax2 = matchInt(raw, "qmax_2\\[(\\d+)\\]");
        v.cell1Mv = matchInt(raw, "voltage_cell1\\[(\\d+)\\]");
        v.cell2Mv = matchInt(raw, "voltage_cell2\\[(\\d+)\\]");
        v.cellsTs = CellAge.timestamp(raw);
    }

    private static int matchInt(String s, String re) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(re).matcher(s);
            return m.find() ? Integer.parseInt(m.group(1)) : -1;
        } catch (Exception e) {
            return -1;
        }
    }
}
