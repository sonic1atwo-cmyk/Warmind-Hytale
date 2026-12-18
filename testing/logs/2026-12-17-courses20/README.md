# 2026-12-17 courses20 - candidate/28 @ f8df4a2

- fork #1: JUMP, landing at 3.95 s, then FAIL "fell below the fork after 6.7 s" (x11.5 y2.2) after following the player.
- fork #2: JUMP (RAMP:BLOCKED), landing then stairs. PASS 5.8 s, followed off.
- fork-blocked: RAMP, stairs at 4.82 s, then FAIL "fell below the fork after 11.4 s".
- 14 step_down at 5.2 m/s (two at 1.2). route_cost: 338 searches, p50 10 us, p95 43 us, max 2995 us.
- Old mob: TERRACE chosen at 8.3 s.
- Owner marks:
  - "stuck? Also theres no animations when the mob is going down 1 block" (224). The mob sat at (39.62,83,26.5), target 3 up at 5.2 away, blocked from 192 to 240 with no route_choice.
  - "stuck again" (336). The mob was on the ground with the target 6 up, blocked repeatedly from 297 to 336, and no TERRACE was chosen.
