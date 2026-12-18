package dev.warmind.hytale.feature;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * On/off switches for Warmind behaviours, so the owner can turn one off in game (/warmind feature name off) without
 * reinstalling. Saved in the plugin data folder as features.properties, so a choice survives a restart.
 * Only features listed in {@link #DEFAULTS} exist.
 */
public final class Features {
    public static final String CALL_FOR_HELP = "callforhelp";
    public static final String PURSUIT = "pursuit", BOOST = "pursuitboost", LADDER_ANIM = "ladderanim",
            HEARING = "hearing", MEMORY = "memory", SQUAD = "squad", JUMP_ANIM = "jumpanim", FALL_DAMAGE = "falldamage",
            /** MOBILITY.md M1: jump and mantle transitions in route choice. Off reproduces candidate/26. */
            ROUTE_PLAN = "routeplan";
    static final Map<String, Boolean> DEFAULTS = Map.ofEntries(Map.entry(CALL_FOR_HELP, true), Map.entry(PURSUIT, true),
            Map.entry(BOOST, false), Map.entry(LADDER_ANIM, true), Map.entry(HEARING, true), Map.entry(MEMORY, true),
            Map.entry(SQUAD, true), Map.entry(JUMP_ANIM, true), Map.entry(FALL_DAMAGE, true), Map.entry(ROUTE_PLAN, true));

    private static final Map<String, Boolean> on = new ConcurrentHashMap<>(DEFAULTS);
    private static Path file;

    private Features() { }

    public static synchronized void open(Path dataDir) {
        on.putAll(DEFAULTS);
        file = dataDir == null ? null : dataDir.resolve("features.properties");
        if (file == null || !Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException ignored) { return; }
        for (String k : DEFAULTS.keySet()) {
            String v = p.getProperty(k);
            if (v != null) on.put(k, Boolean.parseBoolean(v.trim()));
        }
    }

    public static boolean enabled(String name) { return on.getOrDefault(name, false); }

    /** @return false if there is no such feature */
    public static synchronized boolean set(String name, boolean value) {
        if (!DEFAULTS.containsKey(name)) return false;
        on.put(name, value);
        save();
        return true;
    }

    public static Map<String, Boolean> all() { return new TreeMap<>(on); }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        on.forEach((k, v) -> p.setProperty(k, String.valueOf(v)));
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { p.store(w, "Warmind features"); }
        } catch (IOException ignored) { }
    }
}
