# 2026-12-18 courses27 - candidate/35 @ 07140cf

- god mode on; 218 god_block.
- switchback FAIL 120 s (4th time). test_aggro Combat.Chase at 0.02 s; Search.Confused at 1.45 s (wall 5..8 blocks LOS by design) and no state, target or npc events for the mob after that; no test_reaggro. Re-forcing every tick did not hold.
- fork 3 (one run): PASS 6.7 s, JUMP x3, overlaps 0, spacings 0 during the run.
- Free play 284-492 s, owner marks: 299 "still inside eachother", 349 "they seem to get stuck and then resume", 426 "theyre climbing up and then jumping off", 490 "still doing the shimmy".
  - 20 overlap_start, 173 s of overlap ended (Combat.Default 11, Combat.Chase 8); longest 15 s (286-301, three on the roof) and 33-36 s (360-396).
  - 10 melee_space: each one ended its overlap within about 0.5 s. They fired rarely: no melee_space 403-445 while 1a45/2855 sat 0.41 m apart in Combat.Default attacking a still player.
  - 344-348: e68c mantled onto y83 then walked back off to y80 toward the player, twice (the "climbing up then jumping off").
