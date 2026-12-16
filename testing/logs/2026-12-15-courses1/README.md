# Course run 1: candidate/6 @ 7a14489, New World 45, Skeleton_Fighter per course

All 8 builds and 8 clears worked; every clear restored every block (`left: 0`). Results:

| Course | Result | What the log shows |
|---|---|---|
| step1 | PASS 13.2 s | vanilla walk-up, 70/70 HP |
| ladder | FAIL at 45 s | 30 s of route_step alternating (14,80,-2)↔(15,80,-1) next to the ladder (15,80,0); ladder_start at 44.3 s, landed at top 85 at ~46.8 s (just after the limit) |
| farladder | cleared at 37 s | recovery goal stays at the wall corner (19,80,-1), on the ground; never heads to the ladder at (19,80,8); blocked dy +5 |
| hole | cleared at 29 s | route_step alternating (28,75,0)↔(29,75,-1) on the pit floor; ladder (26,75..79,0) never approached |
| downladder | cleared at 28 s | route LADDER to (40,86,0) planned; mob stops at x=40.0 on the wall top edge (y87); no descent ladder_start |
| pillar | cleared at 13 s | DROP to (42,80,0) planned; mob edges to x=5.0 rel (pillar edge) and stays at y84 – runtime maxDrop is 3.0, so the walk controller's ledge guard likely refuses the 4-block step |
| gap | FAIL 4.8 s | vanilla chase walked diagonally off the platform edge; no jump event |
| step2 | cleared at 23 s | rise-2 jump fired (sprint, planned 2.88, lift 6.48) from x5.2; hit the ledge face at x7.1 and fell back to y0 |

Every chase also drops its target about every 10 s (Combat.Chase → Idle/ReturnHome → re-acquired within 0.1 s), which
ends `blocked` with target_lost and restarts recovery.
