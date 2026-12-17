# Warmind recording: session-2026-12-16_18-37-10.jsonl
Length 8.4 min, 1315 lines, 16 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Owner marks
- 84s: test pillar
- 99s: test clear
- 106s: test pillar
- 116s: test clear
- 163s: test tallpillar
- 179s: test clear
- 198s: test pillar
- 207s: test clear
- 215s: test tallpillar
- 229s: test clear
- 234s: test gap
- 253s: test gap
- 264s: test gap
- 282s: test clear
- 289s: test step2
- 345s: test clear
- 351s: test switchback
- 382s: test clear
- 396s: test step1
- 404s: test clear
- 420s: test ladder
- 429s: test clear
- 436s: test farladder
- 447s: test clear
- 453s: test hole
- 463s: test clear
- 469s: test downladder
- 481s: test clear
- 490s: test tallpillar
- 501s: test clear

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 85 | 5dcefdd1 | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Alerted.Default |
| 107 | e6f539aa | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Alerted.Default |
| 165 | aeb95333 | Skeleton_Fighter | player:EmperorOfMankind | 13.4 | still | Alerted.Default |
| 199 | 8ad5f78c | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Alerted.Default |
| 216 | d8024559 | Skeleton_Fighter | player:EmperorOfMankind | 13.4 | still | Alerted.Default |
| 235 | 3fe4de76 | Skeleton_Fighter | player:EmperorOfMankind | 8.0 | still | Alerted.Default |
| 254 | 0cf6495e | Skeleton_Fighter | player:EmperorOfMankind | 8.4 | still | Investigate.Maybe |
| 265 | 9e53e9bd | Skeleton_Fighter | player:EmperorOfMankind | 10.1 | still | Investigate.Maybe |
| 290 | 226c58e6 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 337 | 226c58e6 | Skeleton_Fighter | player:EmperorOfMankind | 3.8 | still | Alerted.Default |
| 362 | 1dd62ee6 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | run | Alerted.Default |
| 397 | cb1456de | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 422 | dca8cf29 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 438 | f21577ec | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 454 | 8221330e | Skeleton_Fighter | player:EmperorOfMankind | 7.0 | run | Alerted.Default |
| 470 | 78bd6241 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 492 | 78b46a48 | Skeleton_Fighter | player:EmperorOfMankind | 13.4 | still | Alerted.Default |

Player detection distance: min 3.8, median 7.8, max 13.4 (17 detections)
- target run: 2 detections, median distance 8.5
- target still: 15 detections, median distance 7.8

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 337 | 226c58e6 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default | not seen | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|

## Blocked episodes (target out of reach, not even asking to move, for 4 s)
| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 169 | aeb95333 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 12.8 | -12.0 | True | 70/70 | 3.0 | 318,92,-2 | 4.1 | moved |
| 220 | d8024559 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 13.4 | -12.0 | True | 70/70 | 3.0 | 342,92,-2 | 4.6 | moved |
| 247 | 3fe4de76 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 3.2 | 3.0 | True | 70/70 | 3.0 | 357,80,-1 | never | - |
| 327 | 226c58e6 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 3.8 | 2.0 | True | 70/70 | 3.0 | 382,80,-6 | 14.2 | target_lost |
| 341 | 226c58e6 | Skeleton_Fighter | Combat.Default | player:EmperorOfMankind | 3.8 | 2.0 | True | 70/70 | 3.0 | 382,80,-6 | never | - |
| 371 | 1dd62ee6 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 11.3 | 0.0 | True | 70/70 | 3.0 | 392,84,-4 | 5.1 | moved |
| 496 | 78b46a48 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 13.4 | -12.0 | True | 70/70 | 3.0 | 460,92,-16 | 4.6 | moved |

## Calls for help (Warmind: idle allies told via vanilla Under_Attack)
| t (s) | caller | role | target | idle allies told | who | their next state |
|---|---|---|---|---|---|---|
| 86 | 5dcefdd1 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 108 | e6f539aa | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 166 | aeb95333 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 200 | 8ad5f78c | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 217 | d8024559 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 236 | 3fe4de76 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 255 | 0cf6495e | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 267 | 9e53e9bd | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 292 | 226c58e6 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 363 | 1dd62ee6 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 398 | cb1456de | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 422 | dca8cf29 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 438 | f21577ec | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 455 | 8221330e | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 471 | 78bd6241 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 493 | 78b46a48 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |

## Hearing and memory (Warmind: idle mob sent to investigate)
| t (s) | NPC | why | player | stance | dist | dy | next state |
|---|---|---|---|---|---|---|---|
| 254 | 0cf6495e | heard | player:EmperorOfMankind | run | 8.0 | 0.0 | Investigate.Maybe |
| 265 | 9e53e9bd | heard | player:EmperorOfMankind | run | 8.0 | 0.0 | Investigate.Maybe |

## Test courses (/warmind test)
| started (s) | course | mob | result | time in course (s) | why |
|---|---|---|---|---|---|
| 84 | pillar | 5dcefdd1 | PASS | 4.6 | made it in 3.5 s, health 70/70 |
| 106 | pillar | e6f539aa | PASS | 4.2 | made it in 3.2 s, health 70/70 |
| 163 | tallpillar | aeb95333 | PASS | 7.6 | made it in 6.6 s, health 70/70 |
| 198 | pillar | 8ad5f78c | PASS | 4.5 | made it in 3.4 s, health 70/70 |
| 215 | tallpillar | d8024559 | PASS | 8.1 | made it in 7.1 s, health 70/70 |
| 234 | gap | 3fe4de76 | PASS | 4.3 | made it in 3.3 s, health 70/70 |
| 253 | gap | 0cf6495e | PASS | 4.7 | made it in 3.7 s, health 70/70 |
| 264 | gap | 9e53e9bd | PASS | 4.9 | made it in 3.9 s, health 70/70 |
| 289 | step2 | 226c58e6 | PASS | 4.8 | made it in 3.8 s, health 70/70 |
| 351 | switchback | 1dd62ee6 | PASS | 27.2 | made it in 26.2 s, health 70/70 |
| 396 | step1 | cb1456de | PASS | 5.0 | made it in 4.0 s, health 70/70 |
| 420 | ladder | dca8cf29 | PASS | 6.0 | made it in 4.9 s, health 68/70 |
| 436 | farladder | f21577ec | PASS | 8.6 | made it in 7.6 s, health 70/70 |
| 453 | hole | 8221330e | INTERRUPTED | 10.8 | cleared before a verdict |
| 469 | downladder | 78bd6241 | PASS | 8.3 | made it in 7.3 s, health 70/70 |
| 490 | tallpillar | 78b46a48 | PASS | 8.1 | made it in 7.1 s, health 70/70 |

## Per-NPC timeline (time spent in each state)
- **5dcefdd1** (Skeleton_Fighter): Combat.Default 18s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~23 blocks; 5 state changes
- **e6f539aa** (Skeleton_Fighter): Combat.Default 53s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~8 blocks; 5 state changes
- **aeb95333** (Skeleton_Fighter): Combat.Default 28s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes
- **8ad5f78c** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **d8024559** (Skeleton_Fighter): Combat.Default 11s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes
- **3fe4de76** (Skeleton_Fighter): Combat.Chase 16s, Combat.Default 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~12 blocks; 6 state changes
- **0cf6495e** (Skeleton_Fighter): Combat.Chase 7s, Combat.Default 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Maybe 0s, Investigate.Default 0s; walked ~15 blocks; 8 state changes
- **9e53e9bd** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 9s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Maybe 0s, Investigate.Default 0s; walked ~40 blocks; 9 state changes
- **226c58e6** (Skeleton_Fighter): Combat.Default 31s, Combat.Chase 28s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~64 blocks; 15 state changes
- **1dd62ee6** (Skeleton_Fighter): Combat.Default 18s, Combat.Chase 15s, Idle.Default 11s, Alerted.Default 1s, Combat.Message 0s; walked ~22 blocks; 7 state changes
- **cb1456de** (Skeleton_Fighter): Combat.Default 20s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **dca8cf29** (Skeleton_Fighter): Combat.Default 12s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes
- **f21577ec** (Skeleton_Fighter): Combat.Default 8s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~16 blocks; 5 state changes
- **8221330e** (Skeleton_Fighter): Combat.Default 9s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~10 blocks; 5 state changes
- **78bd6241** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **78b46a48** (Skeleton_Fighter): Combat.Default 6s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes

## Damage (after armour/filters; cancelled hits not counted)
- npc:Skeleton_Fighter → player:EmperorOfMankind: 50 hits, 809 damage
- player:EmperorOfMankind → npc:Skeleton_Fighter: 3 hits, 3 damage

## Removed (died, despawned or unloaded)
- 106s 5dcefdd1 (Skeleton_Fighter) last state Combat.Default
- 163s e6f539aa (Skeleton_Fighter) last state Combat.Default
- 198s aeb95333 (Skeleton_Fighter) last state Combat.Default
- 215s 8ad5f78c (Skeleton_Fighter) last state Combat.Default
- 234s d8024559 (Skeleton_Fighter) last state Combat.Default
- 254s 3fe4de76 (Skeleton_Fighter) last state Combat.Chase
- 264s 0cf6495e (Skeleton_Fighter) last state Combat.Chase
- 289s 9e53e9bd (Skeleton_Fighter) last state Combat.Default
- 351s 226c58e6 (Skeleton_Fighter) last state Combat.Default
- 396s 1dd62ee6 (Skeleton_Fighter) last state Combat.Default
- 420s cb1456de (Skeleton_Fighter) last state Combat.Default
- 436s dca8cf29 (Skeleton_Fighter) last state Combat.Default
- 453s f21577ec (Skeleton_Fighter) last state Combat.Default
- 469s 8221330e (Skeleton_Fighter) last state Combat.Default
- 490s 78bd6241 (Skeleton_Fighter) last state Combat.Default

