package dev.warmind.hytale.bridge;

import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.asset.builder.BuilderInfo;
import com.hypixel.hytale.server.npc.asset.builder.BuilderManager;

import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Every call into Hytale's own code goes through this package, so a game update that renames something only
 * breaks one place. Checked against server 0.8.1.
 */
public final class Game {
    private Game() { }

    /** Who supplied a role file: our plugin jar, the game's own Assets.zip, some other pack, or we can't tell. */
    public enum Origin { OURS, VANILLA, OTHER, UNKNOWN }

    public record RoleSource(Origin origin, String uri) { }

    /**
     * Which file the game loaded an NPC role from. Uses the file's URI, not its toString(): inside a zip/jar,
     * Path.toString() drops the archive name (Astra's review of e966a6e). Compares archive identity, not names, so a
     * save folder that happens to be called "Warmind" can't fake a match.
     */
    public static RoleSource roleSource(String roleName, Path ownJar) {
        String uri = null;
        try {
            BuilderManager builders = NPCPlugin.get().getBuilderManager();
            int index = builders.getIndex(roleName);
            if (index < 0) return new RoleSource(Origin.UNKNOWN, "(role not found)");
            BuilderInfo info = builders.tryGetBuilderInfo(index);
            if (info == null || info.getPath() == null) return new RoleSource(Origin.UNKNOWN, "(no source path)");
            URI u = info.getPath().toUri();
            uri = u.toString();
            return new RoleSource(classify(u, ownJar), uri);
        } catch (RuntimeException e) {
            return new RoleSource(Origin.UNKNOWN, uri != null ? uri : "(lookup failed: " + e + ")");
        }
    }

    /** Pure classification, kept separate so tools/tests can check it without a running game. */
    public static Origin classify(URI source, Path ownJar) {
        Path archive = archiveOf(source);
        if (archive == null) return "file".equalsIgnoreCase(source.getScheme()) ? Origin.OTHER : Origin.UNKNOWN;
        String name = archive.getFileName() == null ? "" : archive.getFileName().toString();
        if (name.equalsIgnoreCase("Assets.zip")) return Origin.VANILLA;
        if (ownJar == null) return Origin.UNKNOWN; // can't tell ours from someone else's without knowing our own jar
        return same(archive, ownJar) ? Origin.OURS : Origin.OTHER;
    }

    /** For jar:file:///a/b.jar!/inner, the archive /a/b.jar; null when the source isn't inside an archive. */
    static Path archiveOf(URI source) {
        if (!"jar".equalsIgnoreCase(source.getScheme())) return null;
        String s = source.getRawSchemeSpecificPart();
        int bang = s.indexOf("!/");
        if (bang < 0) return null;
        try {
            return Path.of(URI.create(s.substring(0, bang)));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean same(Path a, Path b) {
        try {
            return a.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT)
                    .equals(b.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
