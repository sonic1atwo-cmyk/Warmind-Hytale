# Warmind recording: session-2026-12-15_21-00-34.jsonl
Length 13.3 min, 2281 lines, 23 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Owner marks
- 14s: test step1
- 25s: test clear
- 33s: test ladder
- 58s: the ladder is not against the wall
- 85s: test clear
- 115s: test ladder
- 142s: test clear
- 161s: ladder is badkwards I think
- 174s: test farladder
- 189s: test clear
- 198s: test hole
- 243s: I mean I get its backwards , but the AI should know it can go around to the other side regardless to climb
- 247s: test clear
- 258s: test downladder
- 274s: test clear
- 281s: test pillar
- 298s: test clear
- 335s: I know the pillar worked this time , but the mob just kind of inched its way off the edge instead of just jumping down , looks bad
- 342s: test gap
- 369s: test clear
- 372s: test gap
- 380s: test clear
- 387s: test step2
- 424s: test clear
- 438s: test step1
- 450s: test clear
- 460s: test ladder
- 480s: test ladder
- 496s: test clear
- 503s: test farladder
- 514s: test clear
- 525s: test hole
- 575s: test clear
- 584s: test downladder
- 600s: test clear
- 608s: test pillar
- 619s: test clear
- 634s: make the pillar higher up so it actually takes damage
- 640s: test gap
- 646s: test clear
- 655s: test step2
- 667s: test clear
- 673s: test step2
- 711s: test step2
- 740s: test step2
- 755s: test step2
- 792s: test clear

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 16 | a6b42371 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 35 | f6b77eb0 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 116 | 63b4c6d8 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 175 | 513522d4 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 199 | 9a51f255 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 259 | a1689237 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 282 | b21e3782 | Skeleton_Fighter | player:EmperorOfMankind | 7.2 | still | Alerted.Default |
| 293 | b21e3782 | Skeleton_Fighter | player:EmperorOfMankind | 38.3 | still | Alerted.Default |
| 343 | 6f59dd02 | Skeleton_Fighter | player:EmperorOfMankind | 8.0 | still | Alerted.Default |
| 360 | 6f59dd02 | Skeleton_Fighter | player:EmperorOfMankind | 11.9 | still | Alerted.Default |
| 373 | c0f7e605 | Skeleton_Fighter | player:EmperorOfMankind | 8.5 | run | Alerted.Default |
| 388 | d09237b1 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 404 | d09237b1 | Skeleton_Fighter | player:EmperorOfMankind | 3.7 | still | Alerted.Default |
| 440 | c87b0de7 | Skeleton_Fighter | player:EmperorOfMankind | 9.2 | still | Investigate.Maybe |
| 461 | e21c1aed | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 482 | ca17bf45 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 504 | 33591d1d | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 527 | 763c19a7 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 549 | 763c19a7 | Skeleton_Fighter | player:EmperorOfMankind | 7.0 | still | Alerted.Default |
| 586 | 1df7abdc | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 609 | 308e4318 | Skeleton_Fighter | player:EmperorOfMankind | 7.5 | run | Alerted.Default |
| 642 | 422327d6 | Skeleton_Fighter | player:EmperorOfMankind | 8.1 | run | Alerted.Default |
| 657 | 69e0f1e9 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 675 | c049e07a | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Investigate.Maybe |
| 690 | c049e07a | Skeleton_Fighter | player:EmperorOfMankind | 4.0 | still | Alerted.Default |
| 702 | c049e07a | Skeleton_Fighter | player:EmperorOfMankind | 4.0 | still | Alerted.Default |
| 713 | 68a6a4f7 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 730 | 68a6a4f7 | Skeleton_Fighter | player:EmperorOfMankind | 109.8 | still | Alerted.Default |
| 742 | bd166505 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 756 | 139c51b1 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |

Player detection distance: min 3.7, median 7.3, max 109.8 (30 detections)
- target run: 3 detections, median distance 8.1
- target still: 27 detections, median distance 7.2

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 137 | 63b4c6d8 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl | not seen | not seen |
| 292 | b21e3782 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Idle.Default | 1.8 | not seen |
| 294 | b21e3782 | player:EmperorOfMankind | - | not seen | not seen |
| 358 | 6f59dd02 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 360 | 6f59dd02 | player:EmperorOfMankind | Search.Confused > Search.Prowl | not seen | not seen |
| 404 | d09237b1 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default > Combat.Chase | not seen | not seen |
| 447 | c87b0de7 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl | not seen | not seen |
| 549 | 763c19a7 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 690 | c049e07a | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default > ReturnHome.Default > Idle.Default | 12.4 | not seen |
| 702 | c049e07a | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default | not seen | not seen |
| 728 | 68a6a4f7 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Idle.Default | 2.7 | not seen |
| 731 | 68a6a4f7 | player:EmperorOfMankind | - | not seen | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|

## Blocked episodes (target out of reach, not even asking to move, for 4 s)
| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 44 | f6b77eb0 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.3 | 5.0 | True | 70/70 | 3.0 | 188,80,12 | 11.0 | moved |
| 57 | f6b77eb0 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.5 | 5.0 | True | 70/70 | 3.0 | 188,80,12 | 7.2 | moved |
| 65 | f6b77eb0 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.3 | 5.0 | True | 70/70 | 3.0 | 188,80,12 | 7.2 | moved |
| 122 | 63b4c6d8 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.7 | 5.0 | True | 70/70 | 3.0 | 194,80,16 | 6.8 | moved |
| 205 | 9a51f255 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.5 | 5.0 | True | 70/70 | 3.0 | 20,75,-2 | 10.7 | moved |
| 417 | d09237b1 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 4.8 | 2.0 | True | 70/70 | 3.0 | 22,80,2 | 4.1 | moved |
| 467 | e21c1aed | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.7 | 5.0 | True | 70/70 | 3.0 | 9,80,0 | 7.6 | moved |
| 487 | ca17bf45 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.7 | 5.0 | True | 70/70 | 3.0 | 20,80,0 | 7.6 | moved |
| 532 | 763c19a7 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 7.0 | 5.0 | True | 70/70 | 3.0 | 39,75,-4 | 20.6 | target_lost |

## Calls for help (Warmind: idle allies told via vanilla Under_Attack)
| t (s) | caller | role | target | idle allies told | who | their next state |
|---|---|---|---|---|---|---|
| 17 | a6b42371 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 36 | f6b77eb0 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 117 | 63b4c6d8 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 176 | 513522d4 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 200 | 9a51f255 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 260 | a1689237 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 283 | b21e3782 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 344 | 6f59dd02 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 374 | c0f7e605 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 389 | d09237b1 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 441 | c87b0de7 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 462 | e21c1aed | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 482 | ca17bf45 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 505 | 33591d1d | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 527 | 763c19a7 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 587 | 1df7abdc | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 610 | 308e4318 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 643 | 422327d6 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 658 | 69e0f1e9 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 675 | c049e07a | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 714 | 68a6a4f7 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 742 | bd166505 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 757 | 139c51b1 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |

## Hearing and memory (Warmind: idle mob sent to investigate)
| t (s) | NPC | why | player | stance | dist | dy | next state |
|---|---|---|---|---|---|---|---|
| 439 | c87b0de7 | heard | player:EmperorOfMankind | run | 7.1 | 1.0 | Investigate.Maybe |
| 674 | c049e07a | heard | player:EmperorOfMankind | run | 7.3 | 2.0 | Investigate.Maybe |

## Test courses (/warmind test)
| started (s) | course | mob | result | time in course (s) | why |
|---|---|---|---|---|---|
| 14 | step1 | a6b42371 | PASS | 5.2 | made it in 4.2 s, health 69/70 |
| 33 | ladder | f6b77eb0 | FAIL | 45.0 | didn't make it within 45 s (mob at x8.4 y5.0 z4.5 in the course, on the ground) |
| 115 | ladder | 63b4c6d8 | PASS | 15.2 | made it in 14.2 s, health 70/70 |
| 174 | farladder | 513522d4 | PASS | 9.8 | made it in 8.8 s, health 70/70 |
| 198 | hole | 9a51f255 | FAIL | 45.0 | didn't make it within 45 s (mob at x7.4 y-5.0 z4.5 in the course, on the ground) |
| 258 | downladder | a1689237 | PASS | 11.3 | made it in 10.3 s, health 70/70 |
| 281 | pillar | b21e3782 | PASS | 5.3 | made it in 4.3 s, health 70/70 |
| 342 | gap | 6f59dd02 | PASS | 4.6 | made it in 3.5 s, health 70/70 |
| 372 | gap | c0f7e605 | PASS | 4.8 | made it in 3.8 s, health 70/70 |
| 387 | step2 | d09237b1 | FAIL | 30.0 | didn't make it within 30 s (mob at x7.5 y0.0 z4.5 in the course, on the ground) |
| 438 | step1 | c87b0de7 | PASS | 5.0 | made it in 4.0 s, health 70/70 |
| 460 | ladder | e21c1aed | PASS | 15.8 | made it in 14.8 s, health 70/70 |
| 480 | ladder | ca17bf45 | INTERRUPTED | 15.7 | cleared before a verdict |
| 503 | farladder | 33591d1d | PASS | 10.3 | made it in 9.3 s, health 70/70 |
| 525 | hole | 763c19a7 | FAIL | 45.0 | didn't make it within 45 s (mob at x6.1 y-5.0 z4.5 in the course, on the ground) |
| 584 | downladder | 1df7abdc | PASS | 11.5 | made it in 10.5 s, health 70/70 |
| 608 | pillar | 308e4318 | PASS | 5.7 | made it in 4.7 s, health 70/70 |
| 640 | gap | 422327d6 | PASS | 4.8 | made it in 3.7 s, health 70/70 |
| 655 | step2 | 69e0f1e9 | PASS | 5.3 | made it in 4.3 s, health 70/70 |
| 673 | step2 | c049e07a | FAIL | 30.0 | didn't make it within 30 s (mob at x14.5 y0.0 z4.5 in the course, on the ground) |
| 711 | step2 | 68a6a4f7 | PASS | 5.2 | made it in 4.2 s, health 70/70 |
| 740 | step2 | bd166505 | PASS | 5.1 | made it in 4.1 s, health 70/70 |
| 755 | step2 | 139c51b1 | PASS | 5.2 | made it in 4.3 s, health 70/70 |

## Per-NPC timeline (time spent in each state)
- **a6b42371** (Skeleton_Fighter): Combat.Default 15s, Idle.Default 1s, Combat.Chase 1s, Alerted.Default 1s, Combat.Message 0s; walked ~9 blocks; 5 state changes
- **f6b77eb0** (Skeleton_Fighter): Combat.Chase 40s, Combat.Default 39s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~36 blocks; 9 state changes
- **63b4c6d8** (Skeleton_Fighter): Search.Prowl 35s, Combat.Chase 11s, Combat.Default 9s, Idle.Default 1s, Search.Confused 1s, Alerted.Default 1s, Combat.Message 0s; walked ~9 blocks; 8 state changes
- **513522d4** (Skeleton_Fighter): Combat.Default 15s, Combat.Chase 7s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~16 blocks; 5 state changes
- **9a51f255** (Skeleton_Fighter): Combat.Chase 58s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~43 blocks; 4 state changes
- **a1689237** (Skeleton_Fighter): Combat.Default 12s, Combat.Chase 9s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~10 blocks; 5 state changes
- **b21e3782** (Skeleton_Fighter): Idle.Default 50s, Combat.Default 6s, Combat.Chase 3s, Alerted.Default 1s, Search.Confused 1s, Combat.Message 0s; walked ~9 blocks; 9 state changes
- **6f59dd02** (Skeleton_Fighter): Combat.Default 12s, Search.Prowl 10s, Search.Confused 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Chase 1s, Combat.Message 0s; walked ~22 blocks; 12 state changes
- **c0f7e605** (Skeleton_Fighter): Combat.Default 11s, Idle.Default 1s, Combat.Chase 1s, Alerted.Default 1s, Combat.Message 0s; walked ~7 blocks; 5 state changes
- **d09237b1** (Skeleton_Fighter): Combat.Chase 45s, Combat.Default 3s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~40 blocks; 10 state changes
- **c87b0de7** (Skeleton_Fighter): Search.Prowl 11s, Combat.Default 5s, Combat.Chase 2s, Idle.Default 1s, Search.Confused 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Default 0s, Investigate.Maybe 0s; walked ~9 blocks; 10 state changes
- **e21c1aed** (Skeleton_Fighter): Combat.Chase 11s, Combat.Default 11s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **ca17bf45** (Skeleton_Fighter): Combat.Chase 11s, Combat.Default 9s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **33591d1d** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 7s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~16 blocks; 5 state changes
- **763c19a7** (Skeleton_Fighter): Combat.Chase 56s, Idle.Default 2s, Alerted.Default 1s, Combat.Message 0s, ReturnHome.Default 0s; walked ~31 blocks; 9 state changes
- **1df7abdc** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 8s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **308e4318** (Skeleton_Fighter): Combat.Default 24s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **422327d6** (Skeleton_Fighter): Combat.Default 11s, Idle.Default 1s, Combat.Chase 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **69e0f1e9** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **c049e07a** (Skeleton_Fighter): Combat.Default 21s, Combat.Chase 14s, Alerted.Default 3s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s, Investigate.Maybe 0s, Investigate.Default 0s; walked ~16 blocks; 16 state changes
- **68a6a4f7** (Skeleton_Fighter): Idle.Default 14s, Combat.Default 12s, Search.Confused 2s, Alerted.Default 2s, Combat.Chase 2s, Combat.Message 0s; walked ~6 blocks; 9 state changes
- **bd166505** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **139c51b1** (Skeleton_Fighter): Combat.Chase 32s, Combat.Default 8s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~81 blocks; 12 state changes

## Damage (after armour/filters; cancelled hits not counted)
- npc:Skeleton_Fighter → player:EmperorOfMankind: 74 hits, 1175 damage
- player:EmperorOfMankind → npc:Skeleton_Fighter: 1 hits, 1 damage

## Removed (died, despawned or unloaded)
- 33s a6b42371 (Skeleton_Fighter) last state Combat.Default
- 115s f6b77eb0 (Skeleton_Fighter) last state Combat.Default
- 174s 63b4c6d8 (Skeleton_Fighter) last state Search.Prowl
- 198s 513522d4 (Skeleton_Fighter) last state Combat.Default
- 258s 9a51f255 (Skeleton_Fighter) last state Combat.Chase
- 281s a1689237 (Skeleton_Fighter) last state Combat.Default
- 342s b21e3782 (Skeleton_Fighter) last state Idle.Default
- 372s 6f59dd02 (Skeleton_Fighter) last state Search.Prowl
- 387s c0f7e605 (Skeleton_Fighter) last state Combat.Default
- 438s d09237b1 (Skeleton_Fighter) last state Combat.Chase
- 460s c87b0de7 (Skeleton_Fighter) last state Search.Prowl
- 485s e21c1aed (Skeleton_Fighter) last state Combat.Default
- 503s ca17bf45 (Skeleton_Fighter) last state Combat.Default
- 525s 33591d1d (Skeleton_Fighter) last state Combat.Default
- 584s 763c19a7 (Skeleton_Fighter) last state Combat.Chase
- 608s 1df7abdc (Skeleton_Fighter) last state Combat.Default
- 640s 308e4318 (Skeleton_Fighter) last state Combat.Default
- 655s 422327d6 (Skeleton_Fighter) last state Combat.Default
- 673s 69e0f1e9 (Skeleton_Fighter) last state Combat.Default
- 713s c049e07a (Skeleton_Fighter) last state Combat.Default
- 744s 68a6a4f7 (Skeleton_Fighter) last state Idle.Default
- 758s bd166505 (Skeleton_Fighter) last state Combat.Default

