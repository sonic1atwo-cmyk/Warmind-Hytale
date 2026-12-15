package dev.warmind.hytale.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import dev.warmind.hytale.WarmindPlugin;
import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.Telemetry;

/** /warmind status: version, where the decision log is, and whether our vanilla-role override is the one in use. */
public final class WarmindCommand extends CommandBase {
    public WarmindCommand() {
        super("warmind", "Warmind. Usage: /warmind status | /warmind mark <note> | /warmind feature [<name> on|off]");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void executeSync(CommandContext ctx) {
        String[] a = ctx.getInputString().trim().split("\\s+", 3);
        if (a.length >= 2 && a[1].equalsIgnoreCase("mark")) {
            String note = a.length > 2 ? a[2] : "";
            Telemetry.emit("mark", "note", note);
            DecisionLog.write("owner", "mark", note);
            ctx.sendMessage(Message.raw("Marked in the recording: " + note));
            return;
        }
        if (a.length >= 2 && a[1].equalsIgnoreCase("feature")) {
            String[] f = a.length > 2 ? a[2].trim().split("\\s+") : new String[0];
            if (f.length == 2 && (f[1].equalsIgnoreCase("on") || f[1].equalsIgnoreCase("off"))) {
                boolean v = f[1].equalsIgnoreCase("on");
                if (!Features.set(f[0].toLowerCase(), v)) {
                    ctx.sendMessage(Message.raw("No feature called " + f[0] + ". Features: " + Features.all().keySet()));
                    return;
                }
                Telemetry.emit("feature", "name", f[0].toLowerCase(), "on", v);
                DecisionLog.write("owner", "feature", f[0].toLowerCase() + "=" + v);
            }
            Features.all().forEach((k, v) -> ctx.sendMessage(Message.raw(k + ": " + (v ? "on" : "off"))));
            return;
        }
        Game.RoleSource source = Game.roleSource("Skeleton_Archer_Patrol", WarmindPlugin.get().getFile());
        ctx.sendMessage(Message.raw("Warmind " + WarmindPlugin.VERSION + " loaded."));
        ctx.sendMessage(Message.raw("Decision log: " + DecisionLog.path()));
        ctx.sendMessage(Message.raw("Recording to: " + Telemetry.path()));
        ctx.sendMessage(Message.raw("Skeleton_Archer_Patrol loaded from: " + source.uri()));
        ctx.sendMessage(Message.raw(switch (source.origin()) {
            case OURS -> "Vanilla override: WORKING (our copy is in use)";
            case VANILLA -> "Vanilla override: NOT in use (the game's own Assets.zip won)";
            case OTHER -> "Vanilla override: NOT in use (another pack supplies this role)";
            case UNKNOWN -> "Vanilla override: UNKNOWN (couldn't tell where the role came from)";
        }));
        Features.all().forEach((k, v) -> ctx.sendMessage(Message.raw("Feature " + k + ": " + (v ? "on" : "off"))));
        DecisionLog.write("command", "status", "override=" + source.origin() + " uri=" + source.uri());
    }
}
