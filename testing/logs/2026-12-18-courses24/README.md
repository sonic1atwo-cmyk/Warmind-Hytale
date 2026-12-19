# 2026-12-18 courses24 - candidate/32 @ dea6a21

- suite: switchback FAIL (120 s). test_aggro confirmed the marked target at 0.03 s, but the state stayed Idle.Default for all 118 samples (21 blocked in Idle). fork PASS 6.4 s, fork-blocked PASS 7.2 s.
- fork 3 FAIL (35 s): every route_choice was RAMP "JUMP:unavailable" on the open fork. The primary jumped at 225/238 and ended on the landing pad (x5.2 y3 z7.2) with no mantle_start, while extra ececabd8 mantled cell 49 twice and c122f40f once. No mantle misses (6 of 6 landed), no swings.
- route_cost p95 244 us, max 1752 us.
