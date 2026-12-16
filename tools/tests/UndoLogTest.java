import dev.warmind.hytale.test.UndoLog;
import dev.warmind.hytale.test.UndoLog.Entry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The test-course undo record survives a round trip, partial restores and worlds with spaces in their name. */
public class UndoLogTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("undo"), f = dir.resolve("tests").resolve("undo-x.txt");
        List<Entry> e = List.of(new Entry("New World 37", 1, -64, 3, 42, 5, 0), new Entry("default", -9, 80, 12, 0, 0, 7));
        UndoLog.write(f, e);
        check("round trip keeps every field, spaces in world names too", UndoLog.read(f).equals(e));
        UndoLog.keep(f, List.of(e.get(1)));
        check("partial restore keeps only what's left", UndoLog.read(f).equals(List.of(e.get(1))));
        UndoLog.keep(f, List.of());
        check("nothing left: file removed", !Files.exists(f) && UndoLog.read(f).isEmpty());
        check("no temp file left behind", !Files.exists(f.resolveSibling("undo-x.txt.tmp")));
        System.exit(fails == 0 ? 0 : 1);
    }
}
