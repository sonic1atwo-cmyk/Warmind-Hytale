package dev.warmind.hytale;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.command.WarmindCommand;
import dev.warmind.hytale.log.DecisionLog;

/**
 * Warmind for Hytale. Foundation build: proves the plugin loads, that our asset pack can override a vanilla NPC role
 * (we ship Skeleton_Archer_Patrol unchanged; /warmind status shows which file the game actually used), and gives the
 * decision log every later feature writes to. No mob behaviour changes yet.
 */
public final class WarmindPlugin extends JavaPlugin {
    public static final String VERSION = "0.1.0";
    private static WarmindPlugin instance;

    public WarmindPlugin(JavaPluginInit init) {
        super(init);
        instance = this;
    }

    public static WarmindPlugin get() { return instance; }

    @Override
    protected void setup() {
        DecisionLog.open(getDataDirectory());
        getCommandRegistry().registerCommand(new WarmindCommand());
        getLogger().atInfo().log("Warmind %s set up; decision log at %s", VERSION, DecisionLog.path());
        DecisionLog.write("plugin", "setup", "version=" + VERSION);
    }

    @Override
    protected void start() {
        // Roles are loaded by now; record which file supplied the role we override, so a test log shows the result.
        DecisionLog.write("plugin", "start", "Skeleton_Archer_Patrol from " + Game.roleSource("Skeleton_Archer_Patrol"));
    }

    @Override
    protected void shutdown() {
        DecisionLog.write("plugin", "shutdown", "");
        DecisionLog.close();
    }
}
