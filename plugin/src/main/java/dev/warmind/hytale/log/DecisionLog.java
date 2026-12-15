package dev.warmind.hytale.log;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * One line per AI decision, so a play-test can be read back afterwards:
 * {@code 19:04:12.345 | <who> | <what> | <why>}. "who" is a mob id or a system name. One file per session in the
 * plugin's data folder: {@code decisions/decisions-<date>_<time>.log}. Safe to call from any thread.
 */
public final class DecisionLog {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static BufferedWriter out;
    private static Path file;

    private DecisionLog() { }

    public static synchronized void open(Path dataDir) {
        try {
            Files.createDirectories(dataDir);
            Path dir = dataDir.resolve("decisions");
            Files.createDirectories(dir);
            // one file per session, so a reload never wipes the evidence from the run before it
            file = dir.resolve("decisions-" + java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".log");
            out = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            out = null; // logging must never break the game; lines are simply dropped
        }
    }

    public static synchronized void write(String who, String what, String why) {
        if (out == null) return;
        try {
            out.write(LocalTime.now().format(TIME) + " | " + who + " | " + what + " | " + why);
            out.newLine();
            out.flush();
        } catch (IOException ignored) { }
    }

    public static synchronized Path path() { return file; }

    public static synchronized void close() {
        if (out == null) return;
        try { out.close(); } catch (IOException ignored) { }
        out = null;
    }
}
