# Handoff: what Warmind is, and what we're porting

**Warmind (Minecraft, `sonic1atwo-cmyk/warmind`)** makes hostile mobs behave like a coordinated enemy instead of lone
wanderers. Main systems, roughly in the order they were built:

- **Skeletons:** smart bow AI (lead targets, hold fire if a friend is in the way, relocate to cover), snipers,
  overwatch, sword skeletons, disengaging when hurt.
- **Patrols and camps:** hooded patrols walking long routes, day-time patrols keeping to shade and forests,
  temporary camps around a campfire that decay or get packed up.
- **Caves and sun:** mobs head to caves or dens before sunrise, spawn just inside cave mouths, surge out at dusk;
  miners and burrowing zombies dig toward players.
- **Zombies:** building dirt stairs up to players, breaking leaves, fire-starters, screamer zombie that calls others.
- **Creepers:** stalking, flanking from behind, boosted run-up launches.
- **Hordes and packs:** grouped spawning and travel, regional danger.
- **Navigation (Astra):** shared path flow, climbing, recovery when stuck.
- **Debugging:** every decision logged, `/warmind inspect`, per-tick performance budgets.

**Porting approach:** don't translate Minecraft code line by line - the engines differ. Port the *behaviours*, using
Hytale's own NPC/AI system where it fits. Start with research and one small working behaviour, then build up.

**Open questions for tomorrow:** how much NPC AI a server plugin can change; how pathfinding works; whether new mob
variants need asset packs; how to run a local dev server for testing.
