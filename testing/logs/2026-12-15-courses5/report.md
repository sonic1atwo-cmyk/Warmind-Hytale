# Warmind recording: session-2026-12-15_21-51-27.jsonl
Length 7.7 min, 1355 lines, 12 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Owner marks
- 20s: test step1
- 29s: test clear
- 42s: test ladder
- 52s: test clear
- 60s: test farladder
- 73s: test clear
- 83s: test hole
- 98s: test clear
- 106s: test downladder
- 117s: test clear
- 127s: test pillar
- 140s: test clear
- 147s: test tallpillar
- 161s: test clear
- 201s: it didnt take damage again , and it just edged off the pillar again as well instead of jumping , also I think the jumps should be further out like a player jumping off a ledge or pillar
- 209s: test gap
- 229s: test gap
- 240s: test clear
- 263s: theres still a bit of a delay like before after they jump
- 274s: test step2
- 346s: kinda buggy and inconsistent
- 351s: test clear
- 361s: test switchback
- 391s: test clear
- 396s: test switchback
- 454s: test clear

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 22 | 2f16b74f | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 43 | 59505246 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 61 | 9bc6850b | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 85 | 4871897b | Skeleton_Fighter | player:EmperorOfMankind | 6.9 | run | Alerted.Default |
| 108 | 68542f8c | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 128 | 7b35f290 | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Alerted.Default |
| 148 | deaa9077 | Skeleton_Fighter | player:EmperorOfMankind | 13.4 | still | Alerted.Default |
| 210 | d78ac080 | Skeleton_Fighter | player:EmperorOfMankind | 9.8 | still | Investigate.Maybe |
| 211 | d78ac080 | Skeleton_Fighter | player:EmperorOfMankind | 9.8 | still | Alerted.Default |
| 230 | 346f1267 | Skeleton_Fighter | player:EmperorOfMankind | 8.4 | still | Investigate.Maybe |
| 276 | 7c2f8ffb | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 332 | 7c2f8ffb | Skeleton_Fighter | player:EmperorOfMankind | 4.8 | still | Alerted.Default |
| 346 | 7c2f8ffb | Skeleton_Fighter | player:EmperorOfMankind | 3.9 | still | Alerted.Default |
| 364 | cdfc46c9 | Skeleton_Fighter | player:EmperorOfMankind | 9.8 | run | Investigate.Maybe |
| 364 | cdfc46c9 | Skeleton_Fighter | player:EmperorOfMankind | 9.3 | still | Alerted.Default |
| 413 | 8a1e0d72 | Skeleton_Fighter | player:EmperorOfMankind | 12.1 | run | Alerted.Default |

Player detection distance: min 3.9, median 8.1, max 13.4 (16 detections)
- target run: 3 detections, median distance 9.8
- target still: 13 detections, median distance 7.8

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 211 | d78ac080 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | not seen | not seen |
| 332 | 7c2f8ffb | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 14.1 | not seen |
| 346 | 7c2f8ffb | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default | not seen | not seen |
| 364 | cdfc46c9 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | not seen | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|

## Blocked episodes (target out of reach, not even asking to move, for 4 s)
| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 152 | deaa9077 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 13.4 | -12.0 | True | 70/70 | 3.0 | 240,92,-6 | 4.6 | moved |
| 297 | 7c2f8ffb | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.8 | 2.0 | True | 70/70 | 3.0 | 261,80,-0 | 12.8 | moved |
| 324 | 7c2f8ffb | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 4.7 | 2.0 | True | 70/70 | 3.0 | 268,80,-2 | 12.3 | target_lost |
| 340 | 7c2f8ffb | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 3.9 | 2.0 | True | 70/70 | 3.0 | 264,80,-8 | 10.0 | target_lost |
| 350 | 7c2f8ffb | Skeleton_Fighter | Combat.Default | player:EmperorOfMankind | 3.9 | 2.0 | True | 70/70 | 3.0 | 264,80,-8 | never | - |
| 373 | cdfc46c9 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 7.8 | 0.0 | True | 70/70 | 3.0 | 271,84,-1 | 4.2 | moved |

## Calls for help (Warmind: idle allies told via vanilla Under_Attack)
| t (s) | caller | role | target | idle allies told | who | their next state |
|---|---|---|---|---|---|---|
| 23 | 2f16b74f | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 44 | 59505246 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 62 | 9bc6850b | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 86 | 4871897b | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 109 | 68542f8c | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 129 | 7b35f290 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 149 | deaa9077 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 211 | d78ac080 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 231 | 346f1267 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 276 | 7c2f8ffb | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 347 | 7c2f8ffb | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 365 | cdfc46c9 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 414 | 8a1e0d72 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |

## Hearing and memory (Warmind: idle mob sent to investigate)
| t (s) | NPC | why | player | stance | dist | dy | next state |
|---|---|---|---|---|---|---|---|
| 210 | d78ac080 | heard | player:EmperorOfMankind | run | 9.0 | 0.0 | Investigate.Maybe |
| 230 | 346f1267 | heard | player:EmperorOfMankind | run | 8.1 | 0.0 | Investigate.Maybe |
| 364 | cdfc46c9 | heard | player:EmperorOfMankind | run | 10.1 | 4.0 | Investigate.Maybe |

## Test courses (/warmind test)
| started (s) | course | mob | result | time in course (s) | why |
|---|---|---|---|---|---|
| 20 | step1 | 2f16b74f | PASS | 4.8 | made it in 3.8 s, health 70/70 |
| 42 | ladder | 59505246 | PASS | 5.8 | made it in 4.9 s, health 70/70 |
| 60 | farladder | 9bc6850b | PASS | 8.8 | made it in 7.8 s, health 70/70 |
| 83 | hole | 4871897b | INTERRUPTED | 14.6 | cleared before a verdict |
| 106 | downladder | 68542f8c | PASS | 7.4 | made it in 6.4 s, health 70/70 |
| 127 | pillar | 7b35f290 | PASS | 4.8 | made it in 3.8 s, health 70/70 |
| 147 | tallpillar | deaa9077 | PASS | 8.2 | made it in 7.2 s, health 70/70 |
| 209 | gap | d78ac080 | PASS | 4.7 | made it in 3.7 s, health 70/70 |
| 229 | gap | 346f1267 | PASS | 4.9 | made it in 3.9 s, health 70/70 |
| 274 | step2 | 7c2f8ffb | PASS | 4.4 | made it in 3.4 s, health 70/70 |
| 361 | switchback | cdfc46c9 | INTERRUPTED | 29.7 | cleared before a verdict |
| 396 | switchback | 8a1e0d72 | PASS | 35.1 | made it in 34.1 s, health 70/70 |

## Per-NPC timeline (time spent in each state)
- **2f16b74f** (Skeleton_Fighter): Combat.Default 18s, Idle.Default 1s, Combat.Chase 1s, Alerted.Default 1s, Combat.Message 0s; walked ~8 blocks; 5 state changes
- **59505246** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **9bc6850b** (Skeleton_Fighter): Combat.Default 15s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~17 blocks; 5 state changes
- **4871897b** (Skeleton_Fighter): Combat.Default 16s, Combat.Chase 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~11 blocks; 5 state changes
- **68542f8c** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 4s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **7b35f290** (Skeleton_Fighter): Combat.Default 15s, Combat.Chase 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes
- **deaa9077** (Skeleton_Fighter): Combat.Default 54s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~4 blocks; 5 state changes
- **d78ac080** (Skeleton_Fighter): Combat.Chase 11s, Combat.Default 7s, Idle.Default 2s, Alerted.Default 1s, Combat.Message 0s, Investigate.Maybe 0s; walked ~40 blocks; 10 state changes
- **346f1267** (Skeleton_Fighter): Combat.Chase 41s, Combat.Default 2s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Default 0s, Investigate.Maybe 0s; walked ~16 blocks; 8 state changes
- **7c2f8ffb** (Skeleton_Fighter): Combat.Chase 62s, Combat.Default 21s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~91 blocks; 20 state changes
- **cdfc46c9** (Skeleton_Fighter): Combat.Default 18s, Combat.Chase 13s, Idle.Default 3s, Alerted.Default 1s, Combat.Message 0s, Investigate.Maybe 0s; walked ~40 blocks; 13 state changes
- **8a1e0d72** (Skeleton_Fighter): Combat.Chase 29s, Combat.Default 18s, Idle.Default 17s, Alerted.Default 1s, Combat.Message 0s; walked ~75 blocks; 13 state changes

## Damage (after armour/filters; cancelled hits not counted)
- npc:Skeleton_Fighter → player:EmperorOfMankind: 43 hits, 691 damage

## Removed (died, despawned or unloaded)
- 42s 2f16b74f (Skeleton_Fighter) last state Combat.Default
- 60s 59505246 (Skeleton_Fighter) last state Combat.Default
- 83s 9bc6850b (Skeleton_Fighter) last state Combat.Default
- 106s 4871897b (Skeleton_Fighter) last state Combat.Default
- 127s 68542f8c (Skeleton_Fighter) last state Combat.Default
- 147s 7b35f290 (Skeleton_Fighter) last state Combat.Default
- 209s deaa9077 (Skeleton_Fighter) last state Combat.Default
- 229s d78ac080 (Skeleton_Fighter) last state Combat.Chase
- 274s 346f1267 (Skeleton_Fighter) last state Combat.Chase
- 361s 7c2f8ffb (Skeleton_Fighter) last state Combat.Default
- 396s cdfc46c9 (Skeleton_Fighter) last state Combat.Default

