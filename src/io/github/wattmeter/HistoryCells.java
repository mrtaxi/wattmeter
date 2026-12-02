package io.github.wattmeter;

/** One history row as display strings. Pure Java, testable. */
final class HistoryCells {

    private HistoryCells() {
    }

    static String[] row(CellsHistoryFile.Row row, String date, String time) {
        return new String[]{
                date + " " + time,
                String.valueOf(row.q1),
                String.valueOf(row.q2),
                String.valueOf(row.q1 + row.q2),
                String.valueOf(row.fcc),
                String.valueOf(row.soh),
                row.cycles > 0 ? String.valueOf(row.cycles) : "—"
        };
    }
}
