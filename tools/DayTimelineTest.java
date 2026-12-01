package io.github.wattmeter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Offline check of the 24-hour timeline builder.
 *
 * Covers unsorted input, merge end growth, mode/gap splits, file order and
 * blip filtering. No Android, no device access.
 */
public final class DayTimelineTest {

    private static int failures;
    private static final List<File> TEMP_DIRS = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        mergeSortsUnsortedSegments();
        mergeKeepsTheFarthestEnd();
        differentModesStaySeparate();
        buildReadsFilesInTimeOrder();
        buildSplitsModeAndGap();
        buildIgnoresBlips();
        missingDirectoryIsSafe();
        cleanup();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void mergeSortsUnsortedSegments() {
        List<DayTimelineBuilder.Segment> in = Arrays.asList(
                new DayTimelineBuilder.Segment(500_000, 800_000, true),
                new DayTimelineBuilder.Segment(100_000, 200_000, true));
        List<DayTimelineBuilder.Segment> out = DayTimelineBuilder.merge(in);
        check("unsorted count", 2, out.size());
        checkSegment("unsorted first", out.get(0), 100_000, 200_000, true);
        checkSegment("unsorted second", out.get(1), 500_000, 800_000, true);
    }

    private static void mergeKeepsTheFarthestEnd() {
        List<DayTimelineBuilder.Segment> in = Arrays.asList(
                new DayTimelineBuilder.Segment(100_000, 500_000, true),
                new DayTimelineBuilder.Segment(200_000, 300_000, true));
        List<DayTimelineBuilder.Segment> out = DayTimelineBuilder.merge(in);
        check("overlap count", 1, out.size());
        checkSegment("overlap end", out.get(0), 100_000, 500_000, true);
    }

    private static void differentModesStaySeparate() {
        List<DayTimelineBuilder.Segment> in = Arrays.asList(
                new DayTimelineBuilder.Segment(100_000, 200_000, false),
                new DayTimelineBuilder.Segment(300_000, 400_000, true));
        List<DayTimelineBuilder.Segment> out = DayTimelineBuilder.merge(in);
        check("mode count", 2, out.size());
        checkSegment("discharge kept", out.get(0), 100_000, 200_000, false);
        checkSegment("charge kept", out.get(1), 300_000, 400_000, true);
    }

    private static void buildReadsFilesInTimeOrder() throws Exception {
        File dir = tempDir();
        // Create the later session first to exercise directory order.
        writeSession(dir, "late.csv",
                new long[]{1_500_000, 1_800_000}, new int[]{0, 0});
        writeSession(dir, "early.csv",
                new long[]{1_000_000, 1_200_000}, new int[]{1, 1});

        List<DayTimelineBuilder.Segment> out = DayTimelineBuilder.build(dir, 2_000_000);
        check("file order count", 2, out.size());
        checkSegment("early first", out.get(0), 1_000_000, 1_200_000, true);
        checkSegment("late second", out.get(1), 1_500_000, 1_800_000, false);
    }

    private static void buildSplitsModeAndGap() throws Exception {
        File dir = tempDir();
        writeSession(dir, "split.csv", new long[]{
                        1_000_000, 1_100_000, 1_500_000, 1_600_000,
                        1_700_000, 1_800_000},
                new int[]{1, 1, 1, 1, 0, 0});

        List<DayTimelineBuilder.Segment> out = DayTimelineBuilder.build(dir, 2_000_000);
        check("split count", 3, out.size());
        checkSegment("first charge", out.get(0), 1_000_000, 1_100_000, true);
        checkSegment("second charge", out.get(1), 1_500_000, 1_600_000, true);
        checkSegment("discharge", out.get(2), 1_700_000, 1_800_000, false);
    }

    private static void buildIgnoresBlips() throws Exception {
        File dir = tempDir();
        writeSession(dir, "blip.csv",
                new long[]{1_000_000, 1_010_000}, new int[]{1, 1});
        check("blip dropped", 0,
                DayTimelineBuilder.build(dir, 2_000_000).size());
    }

    private static void missingDirectoryIsSafe() {
        File missing = new File(tempDir(), "missing");
        check("missing dir", 0,
                DayTimelineBuilder.build(missing, 2_000_000).size());
    }

    private static void writeSession(File dir, String name,
                                     long[] times, int[] modes) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("iso,epoch,soc,mv,ma,mah,temp,charging,plugged,power,trusted");
        for (int i = 0; i < times.length; i++) {
            lines.add("x," + times[i]
                    + ",0,0,0,0,0," + modes[i] + ",0,0,1");
        }
        Files.write(new File(dir, name).toPath(), lines);
    }

    private static File tempDir() {
        try {
            File dir = Files.createTempDirectory("wattmeter-timeline").toFile();
            TEMP_DIRS.add(dir);
            return dir;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void cleanup() {
        for (File dir : TEMP_DIRS) delete(dir);
    }

    private static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File child : children) delete(child);
        }
        f.delete();
    }

    private static void check(String name, long expected, long actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }

    private static void checkSegment(String name, DayTimelineBuilder.Segment s,
                                     long start, long end, boolean charging) {
        if (s.start == start && s.end == end && s.charging == charging) {
            System.out.println("PASS " + name + " -> "
                    + start + ".." + end + " charging=" + charging);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected "
                    + start + ".." + end + " charging=" + charging + " got "
                    + s.start + ".." + s.end + " charging=" + s.charging);
        }
    }
}
