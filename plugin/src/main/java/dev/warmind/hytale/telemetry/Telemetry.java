package dev.warmind.hytale.telemetry;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Flight recorder output: one JSON object per line in {@code <data>/telemetry/session-<date-time>.jsonl}.
 * Every line has "t" (seconds since the session started), "ev" (what kind of line) and the fields for that kind.
 * tools/analyze.py reads these files. Writes are cheap and never throw into the game; the file stops growing at
 * {@link #MAX_BYTES} so a forgotten session can't fill the disk.
 */
public final class Telemetry {
    static final long MAX_BYTES = 200L * 1024 * 1024;
    private static BufferedWriter out;
    private static Path file;
    private static long bytes;
    private static long startNanos;

    private Telemetry() { }

    public static synchronized void open(Path dataDir) {
        try {
            Path dir = dataDir.resolve("telemetry");
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            file = dir.resolve("session-" + stamp + ".jsonl");
            out = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
            startNanos = System.nanoTime();
            bytes = 0;
        } catch (IOException e) {
            out = null;
        }
    }

    public static synchronized Path path() { return file; }

    public static double now() { return (System.nanoTime() - startNanos) / 1e9; }

    /** The gauntlet run being summarised, if any (see {@link RunSummary}). Fed every event until test_end. */
    private static RunSummary run;

    public static synchronized void watch(RunSummary r) { run = r; }

    private static void feed(String ev, Object[] kv) {
        RunSummary r = run;
        if (r == null || "gauntlet_summary".equals(ev)) return;
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(String.valueOf(kv[i]), kv[i + 1]);
        try {
            if (r.on(ev, m) != null) {
                run = null;
                java.util.List<Object> f = new java.util.ArrayList<>();
                r.fields().forEach((k, v) -> { f.add(k); f.add(v); });
                emit("gauntlet_summary", f.toArray());
            }
        } catch (RuntimeException e) { run = null; }
    }

    /** Write one line. kv = alternating key, value; values may be String, Number, Boolean or null. */
    public static synchronized void emit(String ev, Object... kv) {
        feed(ev, kv);
        if (out == null || bytes > MAX_BYTES) return;
        if ("error".equals(ev) && repeatedError(kv)) return;
        StringBuilder sb = new StringBuilder(160);
        sb.append("{\"t\":").append(String.format(Locale.ROOT, "%.2f", now())).append(",\"ev\":\"").append(ev).append('"');
        for (int i = 0; i + 1 < kv.length; i += 2) {
            sb.append(",\"").append(kv[i]).append("\":");
            value(sb, kv[i + 1]);
        }
        sb.append('}');
        try {
            out.write(sb.toString());
            out.newLine();
            bytes += sb.length() + 1;
            if (!"npc".equals(ev) && !"player".equals(ev)) out.flush(); // events at once; snapshots in batches
        } catch (IOException ignored) { }
    }

    /** Same error (all fields) at most once per {@link #ERROR_EVERY} s, with a count of what was held back. */
    static final double ERROR_EVERY = 5;
    private static final java.util.Map<String, double[]> errors = new java.util.HashMap<>(); // key -> {lastT, held}

    private static boolean repeatedError(Object[] kv) {
        String key = java.util.Arrays.toString(kv);
        double t = now();
        double[] e = errors.get(key);
        if (e != null && t - e[0] < ERROR_EVERY) { e[1]++; return true; }
        if (errors.size() > 500) errors.clear();
        double held = e == null ? 0 : e[1];
        errors.put(key, new double[]{t, 0});
        if (held > 0) {
            Object[] more = java.util.Arrays.copyOf(kv, kv.length + 2);
            more[kv.length] = "repeatsHeld"; more[kv.length + 1] = (int) held;
            errors.put(key, new double[]{t, 0});
            writeLine("error", more);
            return true;
        }
        return false;
    }

    private static void writeLine(String ev, Object[] kv) {
        StringBuilder sb = new StringBuilder(160);
        sb.append("{\"t\":").append(String.format(Locale.ROOT, "%.2f", now())).append(",\"ev\":\"").append(ev).append('"');
        for (int i = 0; i + 1 < kv.length; i += 2) {
            sb.append(",\"").append(kv[i]).append("\":");
            value(sb, kv[i + 1]);
        }
        sb.append('}');
        try {
            out.write(sb.toString());
            out.newLine();
            bytes += sb.length() + 1;
            out.flush();
        } catch (IOException ignored) { }
    }

    public static synchronized void flush() {
        if (out == null) return;
        try { out.flush(); } catch (IOException ignored) { }
    }

    public static synchronized void close() {
        if (out == null) return;
        try { out.close(); } catch (IOException ignored) { }
        out = null;
    }

    private static void value(StringBuilder sb, Object v) {
        if (v == null) { sb.append("null"); return; }
        if (v instanceof Double d) { sb.append(Double.isFinite(d) ? String.format(Locale.ROOT, "%.2f", d) : "null"); return; }
        if (v instanceof Float f) { value(sb, (double) f); return; }
        if (v instanceof Number || v instanceof Boolean) { sb.append(v); return; }
        sb.append('"');
        String s = v.toString();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 0x20) sb.append(' ');
            else sb.append(c);
        }
        sb.append('"');
    }
}
