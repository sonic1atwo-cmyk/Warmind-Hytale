package dev.warmind.hytale.test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The undo record of a test course, kept on disk (plugin data folder, tests/undo-<player>.txt) before any block is
 * changed, so a crash, an exception or a server restart never loses the only copy. Game-free; tested by UndoLogTest.
 * One line per block: world x y z originalId rotation filler.
 */
public final class UndoLog {
    public record Entry(String world, int x, int y, int z, int id, int rotation, int filler) { }

    private UndoLog() { }

    public static void write(Path file, List<Entry> entries) throws IOException {
        Files.createDirectories(file.getParent());
        StringBuilder sb = new StringBuilder(entries.size() * 32);
        for (Entry e : entries)
            sb.append(e.world().replace(' ', '\u0001')).append(' ').append(e.x()).append(' ').append(e.y()).append(' ')
              .append(e.z()).append(' ').append(e.id()).append(' ').append(e.rotation()).append(' ').append(e.filler()).append('\n');
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, sb, StandardCharsets.UTF_8);
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    public static List<Entry> read(Path file) throws IOException {
        List<Entry> out = new ArrayList<>();
        if (!Files.exists(file)) return out;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] p = line.trim().split(" ");
            if (p.length != 7) continue;
            out.add(new Entry(p[0].replace('\u0001', ' '), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                    Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6])));
        }
        return out;
    }

    /** Keep only what is still to restore; delete the file when nothing is left. */
    public static void keep(Path file, List<Entry> remaining) throws IOException {
        if (remaining.isEmpty()) Files.deleteIfExists(file);
        else write(file, remaining);
    }
}
