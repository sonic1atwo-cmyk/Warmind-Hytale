# 2026-12-18 courses25 - candidate/33 @ a61155e

- suite 2/3: switchback FAIL 120 s; fork PASS 7.1 s (JUMP); fork-blocked PASS 8.3 s (RAMP).
  Switchback: test_aggro went to Combat.Chase at 0.04 s, but 1.4 s later the mob lost sight (Search.Confused, then Prowl, then Idle.Default at 24 s) and wandered on the ground until 120 s.
- fork 3 run 1: PASS 6.5 s. All 3 picked JUMP, 3 mantles on adjacent cells z-46/-45/-44, no claim_wait, no misses, resume 0.03 s, cost p95 156 us.
- fork 3 run 2: FAIL 35 s. Not a valid trial: the player left takeoff at 275.7 and ran laps between the levels for the whole run; RAMP (JUMP:unavailable) was picked after the player had already moved to z6.7. 1 miss, no fall damage, no claim_wait.
