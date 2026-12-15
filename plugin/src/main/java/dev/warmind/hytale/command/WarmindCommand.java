package dev.warmind.hytale.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import dev.warmind.hytale.WarmindPlugin;
import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.log.DecisionLog;

/** /warmind status: version, where the decision log is, and whether our vanilla-role override is the one in use. */
public final class WarmindCommand extends CommandBase {
    public WarmindCommand() {
        super("warmind", "Warmind status. Usage: /warmind status");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void executeSync(CommandContext ctx) {
        String source = Game.roleSource("Skeleton_Archer_Patrol");
        boolean ours = source.toLowerCase(java.util.Locale.ROOT).contains("warmind");
        ctx.sendMessage(Message.raw("Warmind " + WarmindPlugin.VERSION + " loaded."));
        ctx.sendMessage(Message.raw("Decision log: " + DecisionLog.path()));
        ctx.sendMessage(Message.raw("Skeleton_Archer_Patrol loaded from: " + source));
        ctx.sendMessage(Message.raw(ours ? "Vanilla override: WORKING (our copy is in use)"
                : "Vanilla override: NOT in use (the game's own file won)"));
        DecisionLog.write("command", "status", "override=" + (ours ? "ours" : "vanilla") + " source=" + source);
    }
}
