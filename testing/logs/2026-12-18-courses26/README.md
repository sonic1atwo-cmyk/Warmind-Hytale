# 2026-12-18 courses26 - candidate/34 @ 7aefc8b

- god mode on at 11 s; 203 god_block (all entity hits), targeting unaffected.
- fork 3: PASS "caught the player on the roof in 7.7 s". JUMP x3, 3 mantles, 0 misses, resume 0.03 s, cost p95 516 us (first run after load). Owner held position on the roof.
- switchback not run.
- Free play after the test, 30-244 s, owner marks:
  - 164 "weird slow shimmy ... like theyre stuck but not": three mobs in Combat.Default round the player at about 2.0 m; 092eea97 and df4649ad 0.1 m apart for 14 s+.
  - 200 "theyre stuck in eachother": 092eea97 and d8777e6b at the identical spot (11.6,3,3.5).
  - 232 "weird behaviour again": 092eea97 and df4649ad stacked at (10.5,3,0.4) on the y3 level, 228-244 s; both route_choice WAIT "JUMP:unavailable|RAMP:BLOCKED" every 0.87 s; stuck events at 229.9 and 232.0.
  - A pair of mobs was <0.4 m apart in 93 of 219 sampled seconds (42%).
