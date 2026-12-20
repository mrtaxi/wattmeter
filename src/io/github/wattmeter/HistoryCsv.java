package io.github.wattmeter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Friendly CSV formatter for the complete cell history. Pure Java so the
 * format can be tested without Android. Rows are expected oldest first.
 */
final class HistoryCsv {

    static final String HEADER =
            "time_iso,epoch_ms,qmax1_mah,qmax2_mah,sum_mah,fcc_mah,soh_pct,cycles";

    private static final DateTimeFormatter ISO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);

    private HistoryCsv() {
    }

    static String format(List<CellsHistoryFile.Row> rows, ZoneId zone) {
        StringBuilder sb = new StringBuilder();
        sb.append(HEADER).append('\n');
        if (rows != null) {
            for (CellsHistoryFile.Row row : rows) {
                appendRow(sb, row, zone);
            }
        }
        return sb.toString();
    }

    static void write(File file, List<CellsHistoryFile.Row> rows, ZoneId zone)
            throws IOException {
        File dir = file.getParentFile();
        if (dir != null && !dir.exists() && !dir.mkdirs()) {
            throw new IOException("could not create export directory");
        }
        try (FileWriter w = new FileWriter(file)) {
            w.write(format(rows, zone));
        }
    }

    private static void appendRow(StringBuilder sb, CellsHistoryFile.Row row, ZoneId zone) {
        String time = ISO.format(Instant.ofEpochMilli(row.ms).atZone(zone));
        sb.append(time).append(',')
                .append(row.ms).append(',')
                .append(row.q1).append(',')
                .append(row.q2).append(',')
                .append(row.q1 + row.q2).append(',')
                .append(row.fcc).append(',')
                .append(row.soh).append(',');
        if (row.cycles > 0) sb.append(row.cycles);
        sb.append('\n');
    }
}
