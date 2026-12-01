package io.github.wattmeter;

import java.util.Arrays;
import java.util.List;

/**
 * Offline check of the external-command runner: exit codes, merged stderr,
 * output caps and hard timeouts. No Android, no device access.
 */
public final class CommandRunnerTest {

    private static int failures;

    public static void main(String[] args) throws Exception {
        normalOutput();
        nonzeroExit();
        stderrIsMerged();
        emptyOutput();
        outputIsBounded();
        timeoutKillsTheProcess();
        missingCommandFails();

        if (failures == 0) {
            System.out.println("ALL PASS");
        } else {
            System.out.println(failures + " FAILURE(S)");
            System.exit(1);
        }
    }

    private static void normalOutput() throws Exception {
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", "printf 'a\\nb\\n'"),
                3000, 1024, 10);
        check("normal exit", 0, r.exitCode);
        check("normal lines", 2, r.lines.size());
        check("normal first", "a", r.lines.get(0));
        check("normal second", "b", r.lines.get(1));
        check("normal not truncated", false, r.truncated);
        check("normal not timed out", false, r.timedOut);
    }

    private static void nonzeroExit() throws Exception {
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", "printf 'err\\n'; exit 3"),
                3000, 1024, 10);
        check("nonzero exit", 3, r.exitCode);
        check("nonzero keeps output", 1, r.lines.size());
        check("nonzero text", "err", r.lines.get(0));
        check("nonzero not timed out", false, r.timedOut);
    }

    private static void stderrIsMerged() throws Exception {
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", "printf 'out\\n'; printf 'err\\n' >&2"),
                3000, 1024, 10);
        check("stderr exit", 0, r.exitCode);
        check("stderr lines", 2, r.lines.size());
        check("stderr has out", true, r.lines.contains("out"));
        check("stderr has err", true, r.lines.contains("err"));
    }

    private static void emptyOutput() throws Exception {
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", "true"), 3000, 1024, 10);
        check("empty exit", 0, r.exitCode);
        check("empty lines", 0, r.lines.size());
        check("empty not truncated", false, r.truncated);
    }

    private static void outputIsBounded() throws Exception {
        String script = "i=0; while [ $i -lt 100 ]; do echo line$i;"
                + " i=$((i+1)); done";
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", script), 3000, 64, 3);
        check("cap exit", 0, r.exitCode);
        check("cap lines", 3, r.lines.size());
        check("cap truncated", true, r.truncated);
        check("cap not timed out", false, r.timedOut);
    }

    private static void timeoutKillsTheProcess() throws Exception {
        long start = System.nanoTime();
        CommandRunner.Result r = CommandRunner.run(
                Arrays.asList("sh", "-c", "exec sleep 5"),
                200, 1024, 10);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        check("timeout flag", true, r.timedOut);
        check("timeout exit", -1, r.exitCode);
        check("timeout bounded", true, elapsedMs < 2000);
    }

    private static void missingCommandFails() {
        try {
            CommandRunner.run(
                    Arrays.asList("wattmeter-command-that-does-not-exist"),
                    1000, 1024, 10);
            check("missing command throws", false, true);
        } catch (Exception expected) {
            check("missing command throws", true, true);
        }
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

    private static void check(String name, boolean expected, boolean actual) {
        if (expected == actual) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("PASS " + name + " -> " + actual);
        } else {
            failures++;
            System.out.println("FAIL " + name + " expected " + expected
                    + " got " + actual);
        }
    }

    private static void check(String name, int expected, int actual) {
        check(name, (long) expected, (long) actual);
    }

    private static void check(String name, List<String> expected, List<String> actual) {
        check(name, expected.toString(), actual.toString());
    }
}
