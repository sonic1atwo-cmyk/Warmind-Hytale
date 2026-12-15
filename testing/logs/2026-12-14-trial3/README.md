# Trial 3: candidate/1 @ 619eb01, New World 42, one Skeleton_Fighter (3eb63680)

Owner marks (session 22-29-11): "NPCs should seek ladders to pathfind up even if they're actively chasing";
"the skeleton did not jump"; "on my platform that was 4 blocks high, it did not fall down";
"it appears to be stuck in the hole until I go to the ladder that's in it".

## What the logs show
- **Ladder climb works when a ladder is right next to the skeleton.** Session 1: 8 ladder_start in 20 s, then
  ladder_end landed=true at top 85 (player +5). Session 2: 2 starts, landed at top 80. The repeated starts are aborted
  attempts that don't log a ladder_end (the lost-contact path returns without one), so we can't see why they aborted.
- **It doesn't seek a ladder that isn't adjacent.** Session 2: skeleton at (2,78,6) for ~120 s, player 2-4 blocks
  above, 3.5-7.9 away. 6 `blocked` episodes; it only moved when the owner stood by the ladder in the hole.
  PursuitMovement only looks at the skeleton's own cell and the 4 next to it (within 1.25 blocks).
  VerticalRoute, which *does* search for ladders, is built but not hooked to anything in candidate/1.
- **No jumps at all (0 `jump` events).** In these spots the target was 2-5 blocks up. JumpArc only tries rise 0-1.
  The owner's own jumps peaked at 1.9-2.1 blocks high (7 player_jump samples), so a 2-block step up may be jumpable.
- **No drop from height.** Session 1 t147-173: skeleton on top (y85), player 5 below, blocked 21.6 s until the target
  was lost. The pillar-descent plan (VerticalRoute DROP) is not hooked in candidate/1, so this was expected.
- **Vanilla gives up on an unreachable target about every 10 s**: target lost → Idle.Default, re-detected within 0.1 s
  → Alerted → Combat.Message. Seen 8 times in session 2.
- **Call for help fired correctly** (9 calls; each one had 0 candidates because this skeleton was alone).
