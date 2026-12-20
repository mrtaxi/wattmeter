package io.github.wattmeter;

import android.content.Context;

import java.io.File;
import java.util.List;

/** Android wrapper around the append-only cell history file. */
final class CellsHistory {

    private CellsHistory() {
    }

    private static File file(Context c) {
        return new File(new File(c.getFilesDir(), "history"), "cells.csv");
    }

    static void record(Context c, RootReader.Vendor v) {
        if (v == null || !v.ok || v.qmax1 <= 0 || v.qmax2 <= 0) return;
        CellsHistoryFile.record(file(c), System.currentTimeMillis(),
                v.qmax1, v.qmax2, v.fcc, v.soh, v.cycles, v.ageSec,
                v.cellsTs >= 0 ? Math.round(v.cellsTs * 1000.0) : -1,
                v.design);
    }

    static List<CellsHistoryFile.Row> load(Context c, int limit) {
        return CellsHistoryFile.load(file(c), limit);
    }

    static List<CellsHistoryFile.Row> loadAll(Context c) {
        return CellsHistoryFile.loadAll(file(c));
    }
}
