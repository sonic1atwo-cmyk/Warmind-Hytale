package dev.warmind.hytale;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.command.WarmindCommand;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.group.CallForHelpSystem;
import dev.warmind.hytale.telemetry.DamageRecorder;
import dev.warmind.hytale.telemetry.NpcRecorder;
import dev.warmind.hytale.telemetry.PlayerRecorder;
import dev.warmind.hytale.telemetry.Telemetry;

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
        Telemetry.open(getDataDirectory());
        Telemetry.emit("session", "warmind", VERSION);
        // Flight recorder: read-only systems that log what mobs and players do (see docs/RECORDER.md).
        getEntityStoreRegistry().registerSystem(new PlayerRecorder());
        getEntityStoreRegistry().registerSystem(new NpcRecorder());
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.anim.GripGuardSystem());
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.feature.GodModeSystem());
        getEventRegistry().register(com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent.class,
                event -> dev.warmind.hytale.feature.GodMode.disconnect(event.getPlayerRef().getUuid()));
        getEntityStoreRegistry().registerSystem(new DamageRecorder());
        // Behaviour (each can be switched off in game with /warmind feature <name> off).
        Features.open(getDataDirectory());
        dev.warmind.hytale.test.CourseRunner.open(getDataDirectory());
        getEntityStoreRegistry().registerSystem(new CallForHelpSystem());
        try {
            dev.warmind.hytale.nav.ChaseChoice.warmup();
        } catch (RuntimeException e) {
            getLogger().atWarning().log("Route warmup skipped: %s", e.toString());
        }
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.nav.PursuitMovement());
        // SquadBoard declares BEFORE PursuitMovement, so PursuitMovement must already be registered.
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.group.SquadBoard());
        // MeleeSpacingSystem declares AFTER PursuitMovement.
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.group.MeleeSpacingSystem());
        dev.warmind.hytale.anim.ClimbPoseSystem.MANTLING = dev.warmind.hytale.nav.PursuitMovement::mantling;
        dev.warmind.hytale.anim.ClimbPoseSystem.STEPPING_DOWN = dev.warmind.hytale.nav.PursuitMovement::steppingDown;
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.anim.ClimbPoseSystem());
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.anim.FallDamageSystem());
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.perceive.PerceptionSystem());
        getEntityStoreRegistry().registerSystem(new dev.warmind.hytale.test.CourseRunner());
        getCommandRegistry().registerCommand(new WarmindCommand());
        getLogger().atInfo().log("Warmind %s set up; decision log at %s", VERSION, DecisionLog.path());
        DecisionLog.write("plugin", "setup", "version=" + VERSION);
    }

    @Override
    protected void start() {
        // Roles are loaded by now; record which file supplied the role we override, so a test log shows the result.
        Game.RoleSource src = Game.roleSource("Skeleton_Archer_Patrol", getFile());
        DecisionLog.write("plugin", "start", "Skeleton_Archer_Patrol origin=" + src.origin() + " uri=" + src.uri());
        Telemetry.emit("override", "role", "Skeleton_Archer_Patrol", "origin", src.origin().name(), "uri", src.uri());
    }

    @Override
    protected void shutdown() {
        dev.warmind.hytale.feature.GodMode.clear();
        DecisionLog.write("plugin", "shutdown", "");
        Telemetry.emit("session_end");
        Telemetry.close();
        DecisionLog.close();
    }
}
