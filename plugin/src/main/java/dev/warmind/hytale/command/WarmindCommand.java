package dev.warmind.hytale.command;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import dev.warmind.hytale.WarmindPlugin;
import dev.warmind.hytale.bridge.Game;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.feature.GodMode;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.Telemetry;

/** /warmind status: version, where the decision log is, and whether our vanilla-role override is the one in use. */
public final class WarmindCommand extends CommandBase {
    public WarmindCommand() {
        super("warmind", "Warmind. Usage: /warmind status | /warmind god [on|off|status] | /warmind mark <note> | /warmind feature [<name> on|off] | /warmind test [<course> [role]|clear|ladderyaw <deg>|mantleanim <slot> [climb|noclimb] [once|replay]|gauntlet [checkpoint] [open|blocked] [1-5]|suite [m1|course ...]]");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void executeSync(CommandContext ctx) {
        String[] a = ctx.getInputString().trim().split("\\s+", 3);
        if (a.length >= 2 && (a[1].equalsIgnoreCase("god") || a[1].equalsIgnoreCase("godmode"))) {
            if (!ctx.isPlayer()) { ctx.sendMessage(Message.raw("Run this in game as a player.")); return; }
            var player = ctx.senderAs(com.hypixel.hytale.server.core.universe.PlayerRef.class);
            String action = a.length == 3 ? a[2].trim() : "status";
            if (action.equalsIgnoreCase("on") && !player.hasPermission("warmind.god")) {
                ctx.sendMessage(Message.raw("Enabling god mode requires warmind.god permission."));
                return;
            }
            if (!GodMode.apply(player.getUuid(), action)) {
                ctx.sendMessage(Message.raw("Usage: /warmind god on|off|status"));
                return;
            }
            boolean on = GodMode.enabled(player.getUuid());
            if (!action.equalsIgnoreCase("status"))
                Telemetry.emit("god_mode", "player", player.getUsername(), "on", on);
            ctx.sendMessage(Message.raw(on
                    ? "God mode ON until disconnect. Damage blocked. Enemies can still target you in Adventure mode."
                    : "Warmind god mode OFF. Normal damage rules apply."));
            return;
        }
        if (a.length >= 2 && a[1].equalsIgnoreCase("mark")) {
            String note = a.length > 2 ? a[2] : "";
            Telemetry.emit("mark", "note", note);
            DecisionLog.write("owner", "mark", note);
            ctx.sendMessage(Message.raw("Marked in the recording: " + note));
            return;
        }
        if (a.length >= 2 && a[1].equalsIgnoreCase("test")) {
            String[] t = a.length > 2 ? a[2].trim().split("\\s+") : new String[0];
            if (t.length == 0) {
                ctx.sendMessage(Message.raw("Test courses (run in order; stand in an open flat spot, survival mode):"));
                dev.warmind.hytale.test.Courses.ALL.values().forEach(c ->
                        ctx.sendMessage(Message.raw("  /warmind test " + c.name() + "  - " + c.title())));
                ctx.sendMessage(Message.raw("  /warmind test clear  - put the area back"));
                return;
            }
            if (t[0].equalsIgnoreCase("mantleanim")) {
                if (t.length >= 2) {
                    com.hypixel.hytale.protocol.AnimationSlot slot = null;
                    for (var v : com.hypixel.hytale.protocol.AnimationSlot.VALUES) if (String.valueOf(v).equalsIgnoreCase(t[1])) slot = v;
                    if (slot == null) { ctx.sendMessage(Message.raw("Slots: action, serveraction, movement, status, emote, face")); return; }
                    dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_SLOT = slot;
                    for (int k = 2; k < t.length; k++) {
                        if (t[k].equalsIgnoreCase("climb")) dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_CLIMB_FLAG = true;
                        if (t[k].equalsIgnoreCase("noclimb")) dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_CLIMB_FLAG = false;
                        if (t[k].equalsIgnoreCase("replay")) dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_REPLAY = true;
                        if (t[k].equalsIgnoreCase("once")) dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_REPLAY = false;
                    }
                }
                String now = "Mob ledge pull-up animation: slot " + String.valueOf(dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_SLOT)
                        + (dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_CLIMB_FLAG ? ", climb pose underneath" : ", no climb pose")
                        + (dev.warmind.hytale.anim.ClimbPoseSystem.MANTLE_REPLAY ? ", replayed every tick" : ", played once");
                ctx.sendMessage(Message.raw(now));
                Telemetry.emit("mark", "note", "mantleanim " + (a.length > 2 ? a[2].trim() : ""));
                return;
            }
            if (t[0].equalsIgnoreCase("ladderyaw") && t.length == 2) {
                try {
                    dev.warmind.hytale.test.CourseRunner.setLadderYaw(Integer.parseInt(t[1]));
                    ctx.sendMessage(Message.raw("Course ladders will be placed at " + t[1] + " degrees. Rerun the course."));
                } catch (NumberFormatException e) { ctx.sendMessage(Message.raw("Use 0, 90, 180 or 270.")); }
                return;
            }
            if (!ctx.isPlayer()) { ctx.sendMessage(Message.raw("Run this as a player in game.")); return; }
            var ref = ctx.senderAsPlayerRef();
            var pr = ctx.senderAs(com.hypixel.hytale.server.core.universe.PlayerRef.class);
            if (ref == null || !ref.isValid()) { ctx.sendMessage(Message.raw("Couldn't find you in the world.")); return; }
            if (t[0].equalsIgnoreCase("suite")) {
                // MOBILITY.md M1d: /warmind test suite [m1 | course course ...]. Runs back to back, one table at the end.
                java.util.List<String> list = new java.util.ArrayList<>();
                for (int k = 1; k < t.length; k++) if (!t[k].equalsIgnoreCase("m1")) list.add(t[k].toLowerCase());
                if (list.isEmpty()) list = dev.warmind.hytale.test.Suite.M1;
                Telemetry.emit("mark", "note", "test " + a[2].trim());
                dev.warmind.hytale.test.CourseRunner.suite(pr, ref, list);
                return;
            }
            if (t[0].equalsIgnoreCase("gauntlet")) {
                // MOBILITY.md: /warmind test gauntlet [checkpoint] [open|blocked]. Course "<checkpoint>" or "<checkpoint>-blocked".
                String cp = "fork", variant = "open";
                int pursuers = 1;
                for (int k = 1; k < t.length; k++) {
                    if (t[k].equalsIgnoreCase("open") || t[k].equalsIgnoreCase("blocked")) variant = t[k].toLowerCase();
                    else if (t[k].matches("[1-5]")) pursuers = Integer.parseInt(t[k]);
                    else cp = t[k].toLowerCase();
                }
                String course = variant.equals("blocked") ? cp + "-blocked" : cp;
                if (!dev.warmind.hytale.test.Courses.ALL.containsKey(course)) {
                    ctx.sendMessage(Message.raw("No gauntlet checkpoint " + course + " in this build yet."));
                    return;
                }
                ctx.sendMessage(Message.raw("Gauntlet " + cp + " (" + variant + "), " + pursuers + (pursuers == 1 ? " skeleton" : " skeletons") + ", routeplan "
                        + (Features.enabled(Features.ROUTE_PLAN) ? "on" : "off") + ". A summary prints when it ends."));
                Telemetry.watch(new dev.warmind.hytale.telemetry.RunSummary(course, line -> pr.sendMessage(Message.raw(line))));
                dev.warmind.hytale.test.CourseRunner.start(pr, ref, course, null, pursuers - 1);
                Telemetry.emit("mark", "note", "test " + a[2].trim(), "routeplan", Features.enabled(Features.ROUTE_PLAN), "pursuers", pursuers);
                return;
            }
            if (t[0].equalsIgnoreCase("clear")) dev.warmind.hytale.test.CourseRunner.clear(pr, ref);
            else dev.warmind.hytale.test.CourseRunner.start(pr, ref, t[0].toLowerCase(), t.length > 1 ? t[1] : null);
            Telemetry.emit("mark", "note", "test " + a[2].trim());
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
