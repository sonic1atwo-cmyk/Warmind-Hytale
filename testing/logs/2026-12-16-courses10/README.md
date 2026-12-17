# 2026-12-16 courses10 - candidate/16 @ 3951dda (drop touchdown)

- pillar x2, tallpillar (49/70) and step2 PASS. gap graded FAIL "fell into the gap", but the mob had crossed (jump_end 166.43) and then chased the player off the far side (x14.7). That's a grading bug.
- Owner: "ok next fix the pause for the mobs jumping up, and while youre at it, try to find any more of these".
- Pauses found:
  - Climb-jump landing: route resumes 0.43 s after jump_end.
  - Drop-hop landing: speed ramps from 0 to 2.67 over 0.30 s.
  - Run-up start: about a 1 s pause.
  - Under the ledge after a slow walk-off: 4.0 s idle before blocked fired.
