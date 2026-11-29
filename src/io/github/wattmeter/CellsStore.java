package io.github.wattmeter;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Last captured per-cell sample. The driver writes it to dmesg only during
 * charge events, and the kernel log ring buffer overwrites it within hours,
 * so the values are captured when seen and kept in preferences.
 */
final class CellsStore {

    private static final String FILE = "settings";
    private static final String K_Q1 = "cells_q1";
    private static final String K_Q2 = "cells_q2";
    private static final String K_C1 = "cells_c1";
    private static final String K_C2 = "cells_c2";
    private static final String K_T = "cells_sample_ms";

    static final class Data {
        final int qmax1;
        final int qmax2;
        final int cell1Mv;
        final int cell2Mv;
        final long sampleMs;

        Data(int qmax1, int qmax2, int cell1Mv, int cell2Mv, long sampleMs) {
            this.qmax1 = qmax1;
            this.qmax2 = qmax2;
            this.cell1Mv = cell1Mv;
            this.cell2Mv = cell2Mv;
            this.sampleMs = sampleMs;
        }
    }

    private CellsStore() {
    }

    static void save(Context c, int q1, int q2, int c1, int c2, long sampleMs) {
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        p.edit()
                .putInt(K_Q1, q1)
                .putInt(K_Q2, q2)
                .putInt(K_C1, c1)
                .putInt(K_C2, c2)
                .putLong(K_T, sampleMs)
                .apply();
    }

    static Data load(Context c) {
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        int q1 = p.getInt(K_Q1, -1);
        int q2 = p.getInt(K_Q2, -1);
        if (q1 <= 0 || q2 <= 0) return null;
        return new Data(q1, q2, p.getInt(K_C1, -1), p.getInt(K_C2, -1),
                p.getLong(K_T, 0));
    }

    /** True when the pack is known to have two series cells. */
    static boolean isPack(Context c) {
        Data d = load(c);
        return d != null && d.cell1Mv > 0 && d.cell2Mv > 0;
    }
}
