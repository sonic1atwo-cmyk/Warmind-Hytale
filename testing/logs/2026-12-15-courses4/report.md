# Warmind recording: session-2026-12-15_21-32-51.jsonl
Length 7.7 min, 1292 lines, 13 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Owner marks
- 14s: test step1
- 32s: test clear
- 42s: test ladder
- 53s: test clear
- 61s: test farladder
- 73s: test clear
- 78s: test farladder
- 91s: test clear
- 100s: test hole
- 134s: test clear
- 168s: I noticed that the mobs dont face forward when climbing ladders if they are looking a different direction
- 177s: test downladder
- 187s: test clear
- 197s: test pillar
- 210s: test clear
- 218s: test pillar
- 226s: test clear
- 251s: the pillar is better , but I want the mobs JUMPING with animations and everything off like a player would
- 260s: test tallpillar
- 275s: test clear
- 282s: test gap
- 310s: test gap
- 360s: I notice that when the mob jumps over the gap , there is a tiny little delay before it starts moving again , players dont have that when we jumpo across things hardly ever
- 364s: test clear
- 373s: test step2
- 381s: test clear
- 389s: test step2
- 412s: test clear
- 453s: I see the go back to jump 2 blocks works good , but they should figure that out quicker

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 15 | cb0dd794 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 43 | a3f281d0 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 62 | bb3bee2b | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 80 | 323aad67 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 101 | 38f7e57a | Skeleton_Fighter | player:EmperorOfMankind | 6.8 | run | Alerted.Default |
| 178 | ac7853b7 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 198 | 29db5f3a | Skeleton_Fighter | player:EmperorOfMankind | 7.8 | still | Alerted.Default |
| 220 | 5833d35a | Skeleton_Fighter | player:EmperorOfMankind | 9.8 | run | Alerted.Default |
| 261 | f56ff82f | Skeleton_Fighter | player:EmperorOfMankind | 10.0 | still | Alerted.Default |
| 283 | 95940bdb | Skeleton_Fighter | player:EmperorOfMankind | 10.1 | still | Investigate.Maybe |
| 312 | 83fb0455 | Skeleton_Fighter | player:EmperorOfMankind | 8.0 | still | Alerted.Default |
| 336 | 83fb0455 | Skeleton_Fighter | player:EmperorOfMankind | 3.7 | still | Alerted.Default |
| 349 | 83fb0455 | Skeleton_Fighter | player:EmperorOfMankind | 3.7 | still | Alerted.Default |
| 361 | 83fb0455 | Skeleton_Fighter | player:EmperorOfMankind | 3.7 | still | Alerted.Default |
| 375 | 9d9498c5 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 390 | eb28c1c2 | Skeleton_Fighter | player:EmperorOfMankind | 9.8 | still | Investigate.Maybe |

Player detection distance: min 3.7, median 7.2, max 10.1 (16 detections)
- target run: 2 detections, median distance 8.3
- target still: 14 detections, median distance 7.2

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 336 | 83fb0455 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default > ReturnHome.Default > Idle.Default | 13.0 | not seen |
| 349 | 83fb0455 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default > ReturnHome.Default > Idle.Default | 11.4 | not seen |
| 361 | 83fb0455 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default | not seen | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|

## Blocked episodes (target out of reach, not even asking to move, for 4 s)
| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 265 | f56ff82f | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 10.0 | -8.0 | True | 70/70 | 3.0 | 126,88,-8 | 4.9 | moved |
| 308 | 95940bdb | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 3.6 | 3.0 | True | 70/70 | 3.0 | 132,80,-0 | never | - |
| 330 | 83fb0455 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 3.7 | 3.0 | True | 70/70 | 3.0 | 144,80,-6 | 9.7 | target_lost |
| 340 | 83fb0455 | Skeleton_Fighter | Combat.Default | player:EmperorOfMankind | 3.7 | 3.0 | True | 70/70 | 3.0 | 144,80,-6 | 13.0 | target_lost |
| 353 | 83fb0455 | Skeleton_Fighter | Combat.Default | player:EmperorOfMankind | 3.7 | 3.0 | True | 70/70 | 3.0 | 144,80,-6 | 11.3 | target_lost |
| 405 | eb28c1c2 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 2.9 | 2.0 | True | 70/70 | 3.0 | 174,80,-2 | 4.3 | moved |

## Calls for help (Warmind: idle allies told via vanilla Under_Attack)
| t (s) | caller | role | target | idle allies told | who | their next state |
|---|---|---|---|---|---|---|
| 16 | cb0dd794 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 44 | a3f281d0 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 63 | bb3bee2b | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 81 | 323aad67 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 102 | 38f7e57a | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 179 | ac7853b7 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 199 | 29db5f3a | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 221 | 5833d35a | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 262 | f56ff82f | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 284 | 95940bdb | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 313 | 83fb0455 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 376 | 9d9498c5 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 391 | eb28c1c2 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |

## Hearing and memory (Warmind: idle mob sent to investigate)
| t (s) | NPC | why | player | stance | dist | dy | next state |
|---|---|---|---|---|---|---|---|
| 282 | 95940bdb | heard | player:EmperorOfMankind | run | 8.1 | 0.0 | Investigate.Maybe |
| 389 | eb28c1c2 | heard | player:EmperorOfMankind | run | 7.5 | 2.0 | Investigate.Maybe |

## Test courses (/warmind test)
| started (s) | course | mob | result | time in course (s) | why |
|---|---|---|---|---|---|
| 14 | step1 | cb0dd794 | PASS | 5.1 | made it in 4.1 s, health 70/70 |
| 42 | ladder | a3f281d0 | PASS | 6.5 | made it in 5.5 s, health 70/70 |
| 61 | farladder | bb3bee2b | PASS | 9.4 | made it in 8.3 s, health 70/70 |
| 78 | farladder | 323aad67 | PASS | 9.5 | made it in 8.4 s, health 70/70 |
| 100 | hole | 38f7e57a | PASS | 9.5 | made it in 8.5 s, health 70/70 |
| 177 | downladder | ac7853b7 | PASS | 7.2 | made it in 6.2 s, health 70/70 |
| 197 | pillar | 29db5f3a | PASS | 5.2 | made it in 4.2 s, health 70/70 |
| 218 | pillar | 5833d35a | PASS | 5.2 | made it in 4.2 s, health 70/70 |
| 260 | tallpillar | f56ff82f | PASS | 8.3 | made it in 7.3 s, health 70/70 |
| 282 | gap | 95940bdb | PASS | 4.8 | made it in 3.8 s, health 70/70 |
| 310 | gap | 83fb0455 | PASS | 4.4 | made it in 3.4 s, health 70/70 |
| 373 | step2 | 9d9498c5 | PASS | 4.9 | made it in 3.8 s, health 70/70 |
| 389 | step2 | eb28c1c2 | PASS | 4.9 | made it in 3.9 s, health 70/70 |

## Per-NPC timeline (time spent in each state)
- **cb0dd794** (Skeleton_Fighter): Combat.Default 23s, Combat.Chase 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~20 blocks; 5 state changes
- **a3f281d0** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **bb3bee2b** (Skeleton_Fighter): Combat.Default 10s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~17 blocks; 5 state changes
- **323aad67** (Skeleton_Fighter): Combat.Default 13s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~15 blocks; 5 state changes
- **38f7e57a** (Skeleton_Fighter): Combat.Default 52s, Combat.Chase 23s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~79 blocks; 13 state changes
- **ac7853b7** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 4s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~5 blocks; 5 state changes
- **29db5f3a** (Skeleton_Fighter): Combat.Default 16s, Combat.Chase 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~6 blocks; 5 state changes
- **5833d35a** (Skeleton_Fighter): Combat.Default 36s, Combat.Chase 3s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~7 blocks; 5 state changes
- **f56ff82f** (Skeleton_Fighter): Combat.Default 14s, Combat.Chase 6s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~9 blocks; 5 state changes
- **95940bdb** (Skeleton_Fighter): Combat.Chase 23s, Combat.Default 5s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Maybe 0s, Investigate.Default 0s; walked ~65 blocks; 12 state changes
- **83fb0455** (Skeleton_Fighter): Combat.Default 36s, Combat.Chase 21s, Alerted.Default 3s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~44 blocks; 21 state changes
- **9d9498c5** (Skeleton_Fighter): Combat.Default 12s, Idle.Default 1s, Combat.Chase 1s, Alerted.Default 1s, Combat.Message 0s; walked ~7 blocks; 5 state changes
- **eb28c1c2** (Skeleton_Fighter): Combat.Default 61s, Combat.Chase 9s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s, Investigate.Default 0s, Investigate.Maybe 0s; walked ~27 blocks; 9 state changes

## Damage (after armour/filters; cancelled hits not counted)
- npc:Skeleton_Fighter → player:EmperorOfMankind: 47 hits, 754 damage

## Removed (died, despawned or unloaded)
- 42s cb0dd794 (Skeleton_Fighter) last state Combat.Default
- 61s a3f281d0 (Skeleton_Fighter) last state Combat.Default
- 78s bb3bee2b (Skeleton_Fighter) last state Combat.Default
- 100s 323aad67 (Skeleton_Fighter) last state Combat.Default
- 177s 38f7e57a (Skeleton_Fighter) last state Combat.Default
- 197s ac7853b7 (Skeleton_Fighter) last state Combat.Default
- 218s 29db5f3a (Skeleton_Fighter) last state Combat.Default
- 260s 5833d35a (Skeleton_Fighter) last state Combat.Default
- 282s f56ff82f (Skeleton_Fighter) last state Combat.Default
- 312s 95940bdb (Skeleton_Fighter) last state Combat.Chase
- 373s 83fb0455 (Skeleton_Fighter) last state Combat.Default
- 389s 9d9498c5 (Skeleton_Fighter) last state Combat.Default

