# 2026-12-18 courses23 - candidate/31 @ a5d3946 (suite + fork 3)

- SUITE 8/9: gap 3.4, step2 3.8, ladder 5.2, downladder 6.6, mantle 4.9, mantle4 5.5, fork 6.3, fork-blocked 7.1 all PASS.
  switchback FAIL (120 s): "retreat" at 58.3, then nothing until 157.4. Summit at 160.4 and crossed at 163.2, too late.
- landing_resume median 0.03 s (n=23). No mid-grip swings.
- Perf: fork-3 searches p95 45 us, max 124 us. Per-tick route_cost sum p95 59 us, max 2.8 ms (a single setup during the suite).
- fork 3 #1 PASS 6.3 s. #2 FAIL: all three jumped and landed, then dropped off, then two mantled into the same cell
  (mantle_end blocked x3), then TERRACE/WAIT loops. #3 FAIL: WAIT (JUMP:unavailable|RAMP:BLOCKED) from the start, so the pack
  blocked itself. #4 interrupted. Owner marks: "check that", "bugged", "so bugged".
