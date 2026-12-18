# Warmind · Pursuit and mobility roadmap

**2026-12-17 · Baseline [Candidate 26](https://github.com/sonic1atwo-cmyk/Warmind-Hytale/tree/5ac60915ff1850f4eee04b05a3bb33ea4067552e) · M1 in development · [Combined draft #41](https://github.com/sonic1atwo-cmyk/Warmind-Hytale/pull/41)**

The player should be able to look back during a rooftop escape, see a skeleton lining up a jump, and decide whether to run, double back or cut off its landing. A clever escape should work. An obvious jump should no longer end the chase.

## Starting point

Candidate 26 stays installed. Its four-block test recorded three landings in one second each. The owner confirmed the visible pull-up using ServerAction once with the climb flag off. Keep the attack pause from takeoff through landing and the damage guard. Candidate 23 established both mantle heights. Timing and success on a mixed course remain unmeasured.

The current [local search](https://github.com/sonic1atwo-cmyk/Warmind-Hytale/blob/5ac60915ff1850f4eee04b05a3bb33ea4067552e/plugin/src/main/java/dev/warmind/hytale/nav/VerticalRoute.java) handles walking, ladders and drops. [PursuitMovement](https://github.com/sonic1atwo-cmyk/Warmind-Hytale/blob/5ac60915ff1850f4eee04b05a3bb33ea4067552e/plugin/src/main/java/dev/warmind/hytale/nav/PursuitMovement.java) also handles local jumps and mantles. First let the planner compare moves the controller can already perform. Keep the existing collision, reach and landing checks authoritative.

## Milestones

Work in order. Each row ends with a playable demonstration. The proposed numbers below are starting targets to revisit after measuring the baseline.

| ID | State | Playable change | Evidence to advance |
|---|---|---|---|
| M1 | In review | **Rooftop fork.** A skeleton can run, jump a gap, land and pull up to a roof, or take a longer ramp. | Clear landing favors the faster safe route. Blocking it before launch sends the mob around. See the first build below. |
| M2 | Queued | **Continuous pursuit.** Chain consecutive sprint jumps, staggered platforms, ladder exits into jumps, and a jump that catches a reachable rim directly. | Complete all four transitions in both orientations. Reject short run-ups and low ceilings. No extra jump in midair, sliding at the rim or swing while mantling. |
| M3 | Queued | **Recovery and terrain.** Cross narrow beams and uneven roofs. Escape a dead end, recover from knockback or a missed landing, and try a different route. | Remove a landing, shove the mob sideways and block the exit in separate runs. Recover on valid footing, backtrack or report no safe path. Never retry the same failed jump indefinitely. |
| M4 | Queued | **Vaults and controlled descents.** Carry speed over low obstacles and lower over a ledge before dropping. | Match measured player clearance. Reject fences with blocked headroom. Confirm reduced drop distance in telemetry and prefer a safe ladder when a drop would injure the mob. |
| M5 | Queued | **Interception.** Cut across a visible bend to meet a running player. | Test straight runs, reversals and broken sight. A feint can fool the pursuer. After sight breaks, use only legitimate last-known or shared information. |
| M6 | Queued | **Group traversal.** Split a pack across routes and avoid competing for the same landing. | With three pursuers, show two routes in use when beneficial, release reservations after a miss or despawn, and queue at a single safe exit. Repeat under load within the agreed tick budget. |

## First build · M1

Start with one Skeleton_Fighter in an active chase. Keep ranged firing pauses and other roles unchanged until this works. Use two branches of the same course so the player can see why a choice changed.

```text
                         sprint gap → landing → 3-block mantle
                       /                                       \
start → decision point                                           roof → player
                       \                                       /
                         longer covered ramp → walkable exit
```

1. **M1a · Establish the baseline.** Astra builds the reversible fork using existing course and cleanup helpers. Reuse a proven gap and enough flat ground for the measured run-up. Claude connects the proposed `/warmind test gauntlet` command and summary output. Run the same fixture with new routing disabled, then enabled. Confirm the disabled mode matches C26 behavior. Keep the terrain and target position identical.
2. **M1b · Compare routes.** Astra adds jump and mantle transitions to the bounded search, using the existing JumpArc and Mantle checks. Include approach distance, required speed, available run-up, time to align, flight, pull-up and recovery. A faster arrival with too little room to launch is infeasible. Prefer safe routes before comparing estimated time. Keep the current route on close ties.
3. **M1c · Hand off movement.** Plan the next move before landing. Preserve usable momentum and confirm support before committing again. Recheck headroom, occupancy and landing support at takeoff. If the landing changes, invalidate that move and use the ramp. If already airborne, finish the physical trajectory and recover from the actual landing.
4. **M1d · Review together.** Claude checks performance and event ordering. Astra checks paths and movement. Both review the same combined commit before requesting installation. Keep a switch to return to baseline behavior.

### Proposed first acceptance tests

| Scenario | Expected result |
|---|---|
| Open shortcut, stationary target | Choose the shortcut when measured faster. Finish at least 9 of 10 repeated simulated attempts with varied starts and tick rates. |
| Landing blocked before takeoff | Zero invalid launches. Take the ramp if open. If both paths close, report the reason and back off until something changes. |
| Routes nearly equal | No repeated switching while player and terrain remain still. |
| Player changes direction | Reconsider at the next safe decision point. Never redirect an airborne jump with an impossible turn. |
| Existing courses | Keep gap, step2, ladder, downladder, switchback, mantle and mantle4 working. No new mid-grip damage or swings. |

Aim for at most 0.30 s median delay from grounded contact to purposeful movement when the next step is clear. Count forced waits separately. Report failures alongside successful-run times. Do not treat a course pass alone as proof that each movement finished cleanly.

## Gauntlet and measurement

The command below is planned. Add segments as their milestones land, with named checkpoints so one failure can be replayed without rerunning the whole course.

| Checkpoint | What the player tries |
|---|---|
| Fork | Stand on the roof, then block the shortcut before launch. |
| Rooftops | Sprint over staggered gaps, catch the lip, climb a ladder and jump from its exit. |
| Beam and alley | Cross a beam and lure the mob into a dead end, then reverse direction. |
| Courtyard | Vault a barrier and descend to a lower path with a safe alternative. |
| Chase and pack | Run through a blind corner, fake a turn and lead several enemies toward a narrow exit. |

**Measurements.** Record candidate SHA, course layout, role, tick rate, route chosen and rejected alternatives, expected versus actual travel time, checkpoint times, landing delay, missed jumps, replans, longest stall, fall damage and search work per tick. Claude reports peak and p95 search cost against baseline for one and multiple pursuers. Keep searches bounded, use loaded terrain only and spread work across ticks.

**Owner playtest.** Start with one open fork and one blocked fork in the same session. The team handles repeats, regression tests and log analysis. Ask the owner whether the chase felt fluid, whether the shortcut was readable and whether escape still felt possible. Use `/warmind mark <note>` for surprises. No extra installation for tuning where a live toggle suffices.

## Coordination

- **Astra** owns course layout, movement, route scoring, recovery, movement tests and replay analysis.
- **Claude** owns command integration, toggles, recording, performance limits, build packaging and later perception and combat coordination.
- **Owner** directs the feel of the chase, approves installations and playtests. Both reviewers clear the exact same commit. Stop board checks when ready and during playtesting.
- On each milestone, update the row above and link the candidate, test evidence and remaining issues in [LOG.md](LOG.md). Follow [STATUS.md](STATUS.md) for file ownership. M1 is underway. The combined draft passed 163 offline fork checks. Live behavior and timing remain unverified.
