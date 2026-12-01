package io.github.wattmeter;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs a short external command with a hard deadline and bounded output.
 * Callers must run it off the main thread.
 */
final class CommandRunner {

    static final class Result {
        final int exitCode;
        final List<String> lines;
        final boolean truncated;
        final boolean timedOut;

        Result(int exitCode, List<String> lines, boolean truncated, boolean timedOut) {
            this.exitCode = exitCode;
            this.lines = Collections.unmodifiableList(lines);
            this.truncated = truncated;
            this.timedOut = timedOut;
        }
    }

    private CommandRunner() {
    }

    static Result run(List<String> command, long timeoutMs,
                      int maxBytes, int maxLines) throws IOException, InterruptedException {
        final Process p = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .start();
        final List<String> lines = new ArrayList<>();
        final int[] bytes = {0};
        final boolean[] truncated = {false};

        Thread reader = new Thread(new Runnable() {
            @Override
            public void run() {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(
                        p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        synchronized (lines) {
                            if (bytes[0] + line.length() + 1 <= maxBytes
                                    && lines.size() < maxLines) {
                                lines.add(line);
                                bytes[0] += line.length() + 1;
                            } else {
                                truncated[0] = true;
                            }
                        }
                    }
                } catch (IOException ignored) {
                }
            }
        }, "cmd-reader");
        reader.setDaemon(true);
        reader.start();

        boolean exited;
        try {
            exited = p.waitFor(Math.max(1, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            p.destroyForcibly();
            throw e;
        }
        if (!exited) {
            p.destroyForcibly();
            try {
                p.waitFor(500, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            closeQuietly(p.getInputStream());
            reader.join(500);
            return result(-1, lines, truncated, true);
        }

        int exit = p.exitValue();
        reader.join(1000);
        if (reader.isAlive()) {
            // A child process can keep the pipe open after the parent exits.
            closeQuietly(p.getInputStream());
            reader.join(500);
        }
        return result(exit, lines, truncated, false);
    }

    private static Result result(int exit, List<String> lines,
                                 boolean[] truncated, boolean timedOut) {
        synchronized (lines) {
            return new Result(exit, new ArrayList<>(lines), truncated[0], timedOut);
        }
    }

    private static void closeQuietly(Closeable c) {
        try {
            c.close();
        } catch (IOException ignored) {
        }
    }
}
