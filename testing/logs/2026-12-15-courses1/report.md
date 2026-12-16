# Warmind recording: session-2026-12-15_19-49-48.jsonl
Length 14.1 min, 1359 lines, 8 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Owner marks
- 19s: test step1
- 48s: test clear
- 59s: test ladder
- 126s: test clear
- 133s: test farladder
- 170s: test clear
- 589s: test hold
- 595s: test hole
- 624s: test clear
- 739s: test downladder
- 768s: test clear
- 776s: test pillar
- 789s: test clear
- 794s: test gap
- 807s: test clear
- 819s: test test step2
- 825s: test step2
- 849s: test clear

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 21 | f6270c6b | Skeleton_Fighter | player:EmperorOfMankind | 7.2 | run | Investigate.Maybe |
| 71 | fb16862b | Skeleton_Fighter | player:EmperorOfMankind | 7.7 | still | Alerted.Default |
| 84 | fb16862b | Skeleton_Fighter | player:EmperorOfMankind | 5.1 | still | Alerted.Default |
| 101 | fb16862b | Skeleton_Fighter | player:EmperorOfMankind | 5.3 | still | Alerted.Default |
| 124 | fb16862b | Skeleton_Fighter | player:EmperorOfMankind | 7.7 | still | Alerted.Default |
| 134 | 7e3bb08e | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 147 | 7e3bb08e | Skeleton_Fighter | player:EmperorOfMankind | 5.1 | still | Alerted.Default |
| 159 | 7e3bb08e | Skeleton_Fighter | player:EmperorOfMankind | 5.1 | still | Alerted.Default |
| 596 | f9967887 | Skeleton_Fighter | player:EmperorOfMankind | 7.1 | still | Alerted.Default |
| 610 | f9967887 | Skeleton_Fighter | player:EmperorOfMankind | 5.3 | still | Alerted.Default |
| 621 | f9967887 | Skeleton_Fighter | player:EmperorOfMankind | 5.3 | still | Alerted.Default |
| 741 | 824939b6 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 752 | 824939b6 | Skeleton_Fighter | player:EmperorOfMankind | 8.3 | still | Alerted.Default |
| 762 | 824939b6 | Skeleton_Fighter | player:EmperorOfMankind | 8.3 | still | Alerted.Default |
| 777 | 4a11da02 | Skeleton_Fighter | player:EmperorOfMankind | 7.2 | still | Alerted.Default |
| 796 | 41b97b59 | Skeleton_Fighter | player:EmperorOfMankind | 8.0 | still | Alerted.Default |
| 827 | 32f93f24 | Skeleton_Fighter | player:EmperorOfMankind | 7.3 | still | Alerted.Default |
| 844 | 32f93f24 | Skeleton_Fighter | player:EmperorOfMankind | 2.6 | still | Alerted.Default |

Player detection distance: min 2.6, median 7.1, max 9.9 (18 detections)
- target run: 1 detections, median distance 7.2
- target still: 17 detections, median distance 7.1

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 21 | f6270c6b | player:EmperorOfMankind | Investigate.Default > Search.Confused > Search.Prowl > Idle.Default | 17.9 | not seen |
| 84 | fb16862b | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 17.4 | not seen |
| 101 | fb16862b | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 23.0 | not seen |
| 124 | fb16862b | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 147 | 7e3bb08e | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 11.9 | not seen |
| 159 | 7e3bb08e | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 610 | f9967887 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 10.8 | not seen |
| 621 | f9967887 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 752 | 824939b6 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 10.4 | not seen |
| 762 | 824939b6 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase | not seen | not seen |
| 844 | 32f93f24 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Default | not seen | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|

## Blocked episodes (target out of reach, not even asking to move, for 4 s)
| t (s) | NPC | role | state | target | dist | target above (+) / below (-) | grounded | health | max drop | where | ended after (s) | how |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 78 | fb16862b | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.1 | 5.0 | True | 70/70 | 3.0 | 16,80,-2 | 9.8 | target_lost |
| 88 | fb16862b | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.0 | 5.0 | True | 70/70 | 3.0 | 16,80,-2 | 17.3 | target_lost |
| 115 | fb16862b | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 7.7 | -5.0 | True | 62/70 | 3.0 | 16,85,3 | 13.7 | target_lost |
| 141 | 7e3bb08e | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.2 | 5.0 | True | 70/70 | 3.0 | 20,80,-0 | 10.1 | target_lost |
| 151 | 7e3bb08e | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.1 | 5.0 | True | 70/70 | 3.0 | 20,80,-0 | 11.9 | target_lost |
| 163 | 7e3bb08e | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.1 | 5.0 | True | 70/70 | 3.0 | 20,80,-0 | never | - |
| 600 | f9967887 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.4 | 5.0 | True | 70/70 | 3.0 | 30,75,0 | 14.1 | target_lost |
| 614 | f9967887 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 5.3 | 5.0 | True | 70/70 | 3.0 | 30,75,0 | 10.7 | target_lost |
| 747 | 824939b6 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 8.3 | -7.0 | True | 70/70 | 3.0 | 40,87,0 | 8.2 | target_lost |
| 756 | 824939b6 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 8.3 | -7.0 | True | 70/70 | 3.0 | 40,87,0 | 10.4 | target_lost |
| 766 | 824939b6 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 8.3 | -7.0 | True | 70/70 | 3.0 | 40,87,0 | never | - |
| 781 | 4a11da02 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.7 | -4.0 | True | 70/70 | 3.0 | 42,84,0 | 4.4 | moved |
| 786 | 4a11da02 | Skeleton_Fighter | Combat.Chase | player:EmperorOfMankind | 6.0 | -4.0 | True | 70/70 | 3.0 | 42,84,0 | never | - |

## Calls for help (Warmind: idle allies told via vanilla Under_Attack)
| t (s) | caller | role | target | idle allies told | who | their next state |
|---|---|---|---|---|---|---|
| 72 | fb16862b | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 135 | 7e3bb08e | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 597 | f9967887 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 742 | 824939b6 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 778 | 4a11da02 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 796 | 41b97b59 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |
| 828 | 32f93f24 | Skeleton_Fighter | player:EmperorOfMankind | 0 of 0 nearby | - | - |

## Hearing and memory (Warmind: idle mob sent to investigate)
| t (s) | NPC | why | player | stance | dist | dy | next state |
|---|---|---|---|---|---|---|---|
| 21 | f6270c6b | heard | player:EmperorOfMankind | run | 7.1 | 1.0 | Investigate.Maybe |

## Per-NPC timeline (time spent in each state)
- **f6270c6b** (Skeleton_Fighter): Idle.Default 22s, Search.Prowl 13s, Investigate.Default 3s, Search.Confused 2s, Investigate.Maybe 0s; walked ~30 blocks; 6 state changes
- **fb16862b** (Skeleton_Fighter): Combat.Chase 53s, Idle.Default 12s, Combat.Default 5s, Alerted.Default 3s, Combat.Message 0s, ReturnHome.Default 0s; walked ~17 blocks; 21 state changes
- **7e3bb08e** (Skeleton_Fighter): Combat.Chase 458s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~4 blocks; 14 state changes
- **f9967887** (Skeleton_Fighter): Combat.Chase 141s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~0 blocks; 14 state changes
- **824939b6** (Skeleton_Fighter): Combat.Chase 32s, Alerted.Default 3s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~3 blocks; 14 state changes
- **4a11da02** (Skeleton_Fighter): Combat.Chase 16s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~0 blocks; 4 state changes
- **41b97b59** (Skeleton_Fighter): Combat.Chase 29s, Idle.Default 1s, Alerted.Default 1s, Combat.Message 0s; walked ~11 blocks; 4 state changes
- **32f93f24** (Skeleton_Fighter): Combat.Chase 16s, Combat.Default 4s, Alerted.Default 2s, Idle.Default 2s, Combat.Message 0s, ReturnHome.Default 0s; walked ~4 blocks; 9 state changes

## Damage (after armour/filters; cancelled hits not counted)
- player:EmperorOfMankind → npc:Skeleton_Fighter: 8 hits, 8 damage
- npc:Skeleton_Fighter → player:EmperorOfMankind: 2 hits, 34 damage

## Removed (died, despawned or unloaded)
- 59s f6270c6b (Skeleton_Fighter) last state Idle.Default
- 133s fb16862b (Skeleton_Fighter) last state Combat.Chase
- 595s 7e3bb08e (Skeleton_Fighter) last state Combat.Chase
- 740s f9967887 (Skeleton_Fighter) last state Combat.Chase
- 776s 824939b6 (Skeleton_Fighter) last state Combat.Chase
- 794s 4a11da02 (Skeleton_Fighter) last state Combat.Chase
- 825s 41b97b59 (Skeleton_Fighter) last state Combat.Chase

