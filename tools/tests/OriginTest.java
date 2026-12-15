import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.bridge.Game.Origin;

import java.net.URI;
import java.nio.file.*;
import java.util.Map;

/** Override detection, with real zip filesystems (Astra's cases for e966a6e). Run via tools/tests/run-java-tests.sh */
public class OriginTest {
    static int fails;
    static void check(String name, Origin got, Origin want) {
        System.out.println((got == want ? "ok   " : "FAIL ") + name + " -> " + got);
        if (got != want) fails++;
    }
    static Path zipWithRole(Path zip) throws Exception {
        Files.deleteIfExists(zip);
        try (FileSystem fs = FileSystems.newFileSystem(URI.create("jar:" + zip.toUri()), Map.of("create", "true"))) {
            Path r = fs.getPath("/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json");
            Files.createDirectories(r.getParent()); Files.writeString(r, "{}");
        }
        return zip;
    }
    static URI roleUri(Path zip) throws Exception {
        try (FileSystem fs = FileSystems.newFileSystem(zip)) {
            Path r = fs.getPath("/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json");
            if (!r.toString().startsWith("/Server")) throw new AssertionError("expected toString to drop the archive");
            return r.toUri();
        }
    }
    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("origin");
        Path ours = zipWithRole(tmp.resolve("Warmind-0.1.0.jar"));
        Path vanilla = zipWithRole(Files.createDirectories(tmp.resolve("game")).resolve("Assets.zip"));
        Path other = zipWithRole(tmp.resolve("SomeoneElsesPack.jar"));
        Path warmindSave = Files.createDirectories(tmp.resolve("Saves/Warmind/mods/Server/NPC/Roles"));
        Path looseRole = Files.writeString(warmindSave.resolve("Skeleton_Archer_Patrol.json"), "{}");

        check("our jar", Game.classify(roleUri(ours), ours), Origin.OURS);
        check("vanilla Assets.zip", Game.classify(roleUri(vanilla), ours), Origin.VANILLA);
        check("another pack jar", Game.classify(roleUri(other), ours), Origin.OTHER);
        check("folder named Warmind is not ours", Game.classify(looseRole.toUri(), ours), Origin.OTHER);
        check("own jar unknown -> UNKNOWN", Game.classify(roleUri(ours), null), Origin.UNKNOWN);
        check("own jar unknown, vanilla still VANILLA", Game.classify(roleUri(vanilla), null), Origin.VANILLA);
        check("odd scheme", Game.classify(URI.create("memory:/x/y.json"), ours), Origin.UNKNOWN);
        System.exit(fails == 0 ? 0 : 1);
    }
}
