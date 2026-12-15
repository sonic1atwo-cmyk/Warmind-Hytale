# Warmind recording: session-2026-12-14_20-05-23.jsonl
Length 12.7 min, 2793 lines, 5 NPCs seen, players: EmperorOfMankind
Override check: Skeleton_Archer_Patrol origin OURS from `jar:file:///C:/Users/sonic/AppData/Roaming/Hytale/UserData/Mods/Warmind-0.1.0.jar!/Server/NPC/Roles/Undead/Skeleton/Skeleton/Skeleton_Archer_Patrol.json`

## Detections (target gained)
| t (s) | NPC | role | target | distance | target's stance | state |
|---|---|---|---|---|---|---|
| 250 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 9.9 | still | Alerted.Default |
| 273 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 10.0 | still | Alerted.Default |
| 354 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 7.0 | still | Alerted.Default |
| 425 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.0 | still | Alerted.Default |
| 439 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.2 | still | Alerted.Default |
| 452 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.2 | still | Alerted.Default |
| 506 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.4 | still | Alerted.Default |
| 509 | 0a2aca3e | Skeleton_Fighter | player:EmperorOfMankind | 0.1 | run | Alerted.Default |
| 526 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.3 | still | Alerted.Default |
| 533 | 0a2aca3e | Skeleton_Fighter | player:EmperorOfMankind | 14.7 | still | Alerted.Default |
| 533 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 12.7 | still | Alerted.Default |
| 620 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 12.8 | still | Alerted.Default |
| 620 | 0a2aca3e | Skeleton_Fighter | player:EmperorOfMankind | 10.6 | still | Alerted.Default |
| 621 | 48d9e682 | Skeleton_Fighter | npc:Skeleton_Fighter | 20.9 | - | Investigate.Maybe |
| 621 | 1c4004c1 | Skeleton_Fighter | npc:Skeleton_Fighter | 15.7 | - | Investigate.Maybe |
| 621 | 0853c4df | Skeleton_Fighter | npc:Skeleton_Fighter | 14.8 | - | Investigate.Maybe |
| 621 | 1c4004c1 | Skeleton_Fighter | player:EmperorOfMankind | 14.2 | still | Alerted.Default |
| 622 | 0853c4df | Skeleton_Fighter | player:EmperorOfMankind | 14.7 | still | Alerted.Default |
| 623 | 48d9e682 | Skeleton_Fighter | player:EmperorOfMankind | 14.8 | run | Alerted.Default |
| 623 | 0853c4df | Skeleton_Fighter | npc:Skeleton_Fighter | 3.6 | - | Investigate.Maybe |
| 624 | 0853c4df | Skeleton_Fighter | npc:Skeleton_Fighter | 3.4 | - | Investigate.Maybe |
| 627 | 0853c4df | Skeleton_Fighter | player:EmperorOfMankind | 14.6 | crouch | Alerted.Default |
| 640 | a10fc116 | Skeleton_Fighter | player:EmperorOfMankind | 5.8 | still | Alerted.Default |
| 640 | 48d9e682 | Skeleton_Fighter | player:EmperorOfMankind | 5.6 | still | Alerted.Default |
| 640 | 1c4004c1 | Skeleton_Fighter | player:EmperorOfMankind | 5.8 | still | Alerted.Default |
| 640 | 0853c4df | Skeleton_Fighter | player:EmperorOfMankind | 5.8 | still | Alerted.Default |
| 640 | 0a2aca3e | Skeleton_Fighter | player:EmperorOfMankind | 14.3 | still | Alerted.Default |
| 704 | 0a2aca3e | Skeleton_Fighter | player:EmperorOfMankind | 11.7 | still | Alerted.Default |
| 705 | 0853c4df | Skeleton_Fighter | npc:Skeleton_Fighter | 35.3 | - | Investigate.Maybe |
| 705 | 48d9e682 | Skeleton_Fighter | npc:Skeleton_Fighter | 16.3 | - | Investigate.Maybe |
| 705 | 1c4004c1 | Skeleton_Fighter | npc:Skeleton_Fighter | 17.4 | - | Investigate.Maybe |
| 705 | a10fc116 | Skeleton_Fighter | npc:Skeleton_Fighter | 15.7 | - | Investigate.Maybe |
| 707 | 48d9e682 | Skeleton_Fighter | player:EmperorOfMankind | 13.7 | still | Alerted.Default |
| 708 | 1c4004c1 | Skeleton_Fighter | npc:Skeleton_Fighter | 13.8 | - | Investigate.Maybe |
| 708 | a10fc116 | Skeleton_Fighter | npc:Skeleton_Fighter | 10.0 | - | Investigate.Maybe |
| 708 | 1c4004c1 | Skeleton_Fighter | player:EmperorOfMankind | 14.7 | run | Alerted.Default |
| 709 | a10fc116 | Skeleton_Fighter | npc:Skeleton_Fighter | 7.7 | - | Investigate.Maybe |
| 710 | 0853c4df | Skeleton_Fighter | player:EmperorOfMankind | 14.5 | run | Alerted.Default |
| 711 | a10fc116 | Skeleton_Fighter | npc:Skeleton_Fighter | 10.6 | - | Investigate.Maybe |

Player detection distance: min 0.1, median 10.3, max 14.8 (26 detections)
- target crouch: 1 detections, median distance 14.6
- target run: 4 detections, median distance 14.6
- target still: 21 detections, median distance 9.9

## Losing a target, and getting back to normal
Idle is a state; *resumed route* means it is following a path again and actually asking to move.
| t (s) | NPC | lost | states after | Idle after (s) | resumed route after (s) |
|---|---|---|---|---|---|
| 272 | a10fc116 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 24.6 | not seen |
| 283 | a10fc116 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Alerted.Default | 13.1 | not seen |
| 425 | a10fc116 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > ReturnHome.Default | 13.6 | not seen |
| 439 | a10fc116 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 13.6 | not seen |
| 452 | a10fc116 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > ReturnHome.Default | 54.0 | not seen |
| 506 | a10fc116 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > ReturnHome.Default > Idle.Default | 19.2 | not seen |
| 526 | a10fc116 | player:EmperorOfMankind | Alerted.Default > Combat.Message > Combat.Chase > Search.Confused > Alerted.Default | 44.3 | not seen |
| 532 | 0a2aca3e | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 34.1 | not seen |
| 532 | a10fc116 | player:EmperorOfMankind | Search.Confused > Alerted.Default > Combat.Message > Combat.Chase > Combat.Default | 37.4 | not seen |
| 554 | 0a2aca3e | player:EmperorOfMankind | Search.Confused > Search.Prowl > Idle.Default > Alerted.Default > Combat.Message | 12.4 | not seen |
| 554 | a10fc116 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Alerted.Default | 15.7 | not seen |
| 621 | 48d9e682 | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 49.0 | not seen |
| 621 | 1c4004c1 | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 49.1 | not seen |
| 621 | 0853c4df | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Search.Confused > Investigate.Maybe | 1.7 | not seen |
| 623 | 0853c4df | player:EmperorOfMankind | Search.Confused > Investigate.Maybe > Idle.Default > Investigate.Maybe > Idle.Default | 0.1 | not seen |
| 623 | 0853c4df | npc:Skeleton_Fighter | Investigate.Maybe > Idle.Default > Alerted.Default > Combat.Message > Combat.Chase | 0.6 | not seen |
| 624 | 0853c4df | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 46.5 | not seen |
| 639 | 0a2aca3e | player:EmperorOfMankind | Search.Prowl > Alerted.Default > Combat.Message > Combat.Chase > Search.Confused | 30.4 | not seen |
| 639 | 0853c4df | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 31.4 | not seen |
| 639 | 48d9e682 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 31.6 | not seen |
| 639 | 1c4004c1 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 31.7 | not seen |
| 639 | a10fc116 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Alerted.Default > Combat.Message > Combat.Chase | 31.0 | not seen |
| 655 | 0a2aca3e | player:EmperorOfMankind | Search.Confused > Search.Prowl > Idle.Default > Alerted.Default > Combat.Message | 14.0 | not seen |
| 655 | 0853c4df | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Investigate.Maybe | 15.1 | not seen |
| 655 | 48d9e682 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Investigate.Maybe | 15.2 | not seen |
| 655 | 1c4004c1 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Investigate.Maybe | 15.3 | not seen |
| 655 | a10fc116 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default > Investigate.Maybe | 14.7 | not seen |
| 705 | 0853c4df | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Search.Confused > Search.Prowl | 29.2 | not seen |
| 705 | 48d9e682 | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 28.4 | not seen |
| 705 | 1c4004c1 | npc:Skeleton_Fighter | Investigate.Maybe > Investigate.Default > Alerted.Default > Combat.Message > Combat.Chase | 28.3 | not seen |
| 705 | a10fc116 | npc:Skeleton_Fighter | Investigate.Maybe > Idle.Default > Investigate.Maybe > Idle.Default > Investigate.Maybe | 3.0 | not seen |
| 708 | 1c4004c1 | npc:Skeleton_Fighter | Alerted.Default > Combat.Message > Combat.Chase > Combat.Default > Combat.Chase | 25.3 | not seen |
| 708 | a10fc116 | npc:Skeleton_Fighter | Investigate.Maybe > Idle.Default > Investigate.Maybe > Investigate.Default > Search.Confused | 1.2 | not seen |
| 709 | a10fc116 | npc:Skeleton_Fighter | Investigate.Maybe > Investigate.Default > Search.Confused > Search.Prowl > Idle.Default | 20.3 | not seen |
| 711 | a10fc116 | npc:Skeleton_Fighter | Search.Confused > Search.Prowl > Idle.Default | 17.9 | not seen |
| 719 | 0a2aca3e | player:EmperorOfMankind | Search.Confused > Search.Prowl > Idle.Default | 13.6 | not seen |
| 719 | 0853c4df | player:EmperorOfMankind | Search.Confused > Search.Prowl > Idle.Default | 15.1 | not seen |
| 719 | 48d9e682 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default | 14.3 | not seen |
| 719 | 1c4004c1 | player:EmperorOfMankind | Combat.Chase > Search.Confused > Search.Prowl > Idle.Default | 14.1 | not seen |

## Stuck episodes (asking to move for 4 s but moved < 0.5 blocks)
| t (s) | NPC | role | state | on route | grounded | where | freed after (s) |
|---|---|---|---|---|---|---|---|

## Per-NPC timeline (time spent in each state)
- **a10fc116** (Skeleton_Fighter): Idle.Default 215s, Combat.Chase 161s, Combat.Default 87s, Search.Prowl 51s, Alerted.Default 10s, Search.Confused 10s, ReturnHome.Default 4s, Investigate.Default 4s, Combat.Message 1s, Investigate.Maybe 0s; walked ~618 blocks; 108 state changes
- **0a2aca3e** (Skeleton_Fighter): Idle.Default 122s, Combat.Chase 66s, Search.Prowl 35s, Combat.Default 23s, Search.Confused 7s, Alerted.Default 3s, Combat.Message 0s; walked ~41 blocks; 29 state changes
- **48d9e682** (Skeleton_Fighter): Idle.Default 99s, Combat.Chase 30s, Search.Prowl 26s, Combat.Default 11s, Search.Confused 4s, Investigate.Default 3s, Alerted.Default 3s, Combat.Message 0s, Investigate.Maybe 0s; walked ~244 blocks; 33 state changes
- **1c4004c1** (Skeleton_Fighter): Idle.Default 99s, Combat.Chase 28s, Search.Prowl 26s, Combat.Default 13s, Search.Confused 4s, Alerted.Default 2s, Investigate.Default 0s, Combat.Message 0s, Investigate.Maybe 0s; walked ~235 blocks; 37 state changes
- **0853c4df** (Skeleton_Fighter): Idle.Default 98s, Search.Prowl 27s, Combat.Chase 24s, Combat.Default 9s, Investigate.Default 6s, Search.Confused 4s, Alerted.Default 4s, Combat.Message 0s, Investigate.Maybe 0s; walked ~255 blocks; 43 state changes

## Damage (after armour/filters; cancelled hits not counted)
- player:EmperorOfMankind → npc:Skeleton_Fighter: 66 hits, 66 damage
- npc:Skeleton_Fighter → player:EmperorOfMankind: 45 hits, 720 damage
