# Testing features in game

`/warmind test` lists the courses. `/warmind test <course>` builds that course next to you (it clears a box about
17 x 11 x 21 blocks just east of you, saving every block), spawns one test mob (Skeleton_Fighter; add a role name to use
another, e.g. `/warmind test ladder Zombie`), puts you at the goal, and grades the run by itself:

- chat says `PASS <course>: ...` or `FAIL <course>: ...` with the time, or where the mob got stuck;
- the recording gets `test_start` / `test_end` (and everything the mob did in between), so we can read why.

`/warmind test clear` puts every block back and removes the mob. Running a course again (or another one) clears the
previous one first. Use survival mode (mobs ignore creative players) and an open, flat spot.

**Use a disposable test world.** Before anything changes, the course checks that the whole area is loaded and has no
block with contents (chests, benches...); otherwise it refuses and changes nothing. The undo record (block id,
rotation, filler of every changed block) is written to `tests/undo-<your id>.txt` in the plugin data folder *before*
building, so a crash or restart doesn't lose it; blocks that can't be restored yet stay in it until the next
`/warmind test clear` near the area. It can't restore block contents, which is why those areas are refused.

The result shows **big on screen** and in chat (`PASS <course>: ...` / `FAIL <course>: ...`); a "10 seconds left"
warning shows before the limit. **Let each course run until it says PASS or FAIL.** Clearing or starting another
course early logs it as INTERRUPTED (no verdict).

**Pass** = the mob stands on the ground (not on a rung, not mid-air) inside the course's landing area for 1 s, alive,
before the time limit. A mob that dies, despawns or arrives late fails; on `gap`, falling in fails at once.

Course ladders are placed flat against their wall (each wall side gets its own yaw). If they still look wrong in game, `/warmind test ladderyaw 90` (or 180, 270) turns all of them by that much; rerun the course.

## Movement courses, in order

| Course | Checks | Pass |
|---|---|---|
| step1 | baseline 1-block step (vanilla can do it) | on the step within 30 s |
| ladder | ladder right in front of a 5-block wall | on the wall top within 45 s |
| farladder | the only ladder is 8 blocks along the wall | on the wall top within 60 s |
| hole | out of a 5-deep pit by its ladder | on the ground on your side within 45 s |
| downladder | down a ladder from a 7-block wall (too high to drop) | on the ground at the foot within 45 s |
| pillar | down off a 5-block pillar (takes some damage) | on the ground toward you, alive, within 30 s |
| tallpillar | down off a 12-block pillar, no other way: weigh damage vs health | on the ground toward you, alive, within 30 s (health shown) |
| gap | jump a 2-block gap between 3-high platforms | on the far platform within 30 s; falling in fails |
| step2 | jump up a 2-block ledge, no ladder | on the ledge within 30 s |

Group and detection courses (call for help, squad spacing, hearing, memory) come next, once movement passes.

## Switchback

After the individual tests, use `/warmind test switchback` in an empty, disposable world with open sky.
Stay on the goal for up to 120 seconds. The skeleton starts facing a dead end. It must retreat west,
round either arm and climb to the first platform. Reaching the summit opens a second bridge.
It can jump the two-block trench, take either bridge or recover on the trench ladder after a fall.
The course gives the mob no directions.

A pass requires the retreat, summit and crossing in order, then one second alive on the goal platform.
Chat shows checkpoints and the path summary. The recorder adds `test_checkpoint`, `test_gate` and
`test_path`. Distance is 3D travel. A stall is four seconds within half a block of an anchor, including
time spent idle. Use `/warmind test clear` after the result.

## Ledge grabs

In a disposable test world, run `/warmind test mantle` for three blocks and
`/warmind test mantle4` for four. Remain on the platform through the verdict.
Use `/warmind test clear` after each run. Compare with `step2` and `ladder`
to check that an ordinary jump and ladder climb still work.

The course grades arrival. Confirm the movement separately in the recorder.
Look for `mantle_start` with the expected rise, `mantle_grab` with the hand reach,
then `mantle_end` with reason `landed` for the same mob. A miss or blocked rim
must release the mob. Check that its feet clear the edge before it moves across
and that it continues chasing after landing.

These first trials cover a direct ground approach to a solid wall with open space
above it. Four blocks is a provisional ceiling based on the
[Hytale development update](https://hytale.com/news/2021/11/2021-11-24-winter-2021-development-update/).
Compare player jumps from the same base in the current build before tuning reach.

## Deferred: switchback (detection milestone)

Agreed by Claude and Astra on 2026-12-18 after candidate 35. Switchback's wall (x5..8) blocks line of sight by design.
Vanilla drops the target to Search.Confused about 1.4 s in, and forcing the state and marked target every tick did not
hold (C32 to C35: four FAILs at 120 s). Passing it needs last-known-position pursuit, which belongs to detection
(priority 2), not movement. It is out of `/warmind test suite` (M1) and the forced test aggro is removed. It stays
runnable as `/warmind test switchback`, its recorded FAILs stand, and it is not counted as passed.

