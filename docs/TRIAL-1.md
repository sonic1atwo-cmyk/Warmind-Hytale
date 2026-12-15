# Trial 1: watch a stock skeleton patrol (owner's guide)

No mods, no code, nothing installed. Vanilla Hytale 0.8.1 only. Astra designed the runs; Claude wrote the steps.

Command names below were read from the 0.8.1 server files. Exact argument order wasn't, so if a command complains,
type it with no arguments (or `/help npc`, `/help path`) and it will print its usage.

## Setup (once)
1. New world: Creative, flat if you can (Flat preset). Name it `Warmind Trial 1`.
2. Stand where the patrol should start. Pick a spot ~20 blocks away for the other end, in plain view, nothing in
   between.
3. Make the path:
   - `/path new trial1` at the start point,
   - walk to the far end, `/path add`,
   - `/path list` should show `trial1` with 2 nodes.
   `/path new` puts marker 1 at your position; `/path add` adds marker 2. Check both are loaded before spawning.
4. Spawn one archer on the start point: `/npc spawn Skeleton_Archer_Patrol`.
   Stock patrol roles look for a path within 30 blocks, so it should pick up `trial1` by itself.
5. Turn on the debug views, looking at the skeleton:
   `/npc debug set VisPath,DisplayState,DisplayTarget,VisLeashPosition` (one argument, comma-separated)
   (`/npc debug presets` lists ready-made sets; `/npc debug clear` turns them off.)
6. Switch to Adventure or Survival mode when you want it to fight you; stay in Creative to watch only.

## Runs (one change per run)
Write down for each: what state the debug text shows, which path node it's heading to, whether it actually reaches
each end, how long it takes to get going again after something interrupts it, and anything odd (stuck, spinning,
overlapping).

| Run | What to do | What to note |
|---|---|---|
| A | Just watch 3 full round trips | time per round trip; does it pause at the ends; any wobble |
| B | Put a short 2-block-high wall across the path mid-way, with room to walk around it, watch ~30 s, then remove it | does it go round, stop, or give up; how long to resume after removal |
| C | Survival: let it see you, fight briefly, then fly/run out of range | which state it goes into; does it return to the path and to which node; how long |
| D | Save & quit, reload the world | is it still there; still patrolling; same node |
| E | Build a 1-wide doorway on the path, spawn 3 more archers next to the first | count each crossing separately; separately spawned archers aren't a confirmed flock |

## Afterwards
- Screenshots are fine; a short note per run is enough. Put them in `testing/logs/` or just tell Claude.
- Client log is `%APPDATA%\Hytale\UserData\Logs\<date>_client.log`; Claude can read it from there.

*Status: trial A–J completed 2026-12-14; results on the board. Kept for reference.*
