# Flight recorder

So Claude and Astra can see what mobs actually did in a play-test, without the owner having to describe it.

**In game:** nothing to do. Recording starts when the world loads. Optional: `/warmind mark <note>` stamps a moment
("blocked the path now", "crouching from here"). `/warmind status` shows where the file is.

**Where:** the plugin's data folder, `telemetry/session-<date>_<time>.jsonl` (in single player that's inside the save,
under its `mods` folder). Claude can read it straight from the owner's PC.

**What's recorded** (read-only; it never changes a mob):

| Line (`ev`) | When | Fields |
|---|---|---|
| `session`, `session_end`, `override` | start/stop; which file the game used for our overridden role | |
| `player` | each player, once a second | name, position, stance (still/walk/run/sprint/crouch) |
| `seen` | first time an NPC comes within 64 blocks of a player | id (first 8 of its UUID), role, position |
| `npc` | each tracked NPC once a second while a player is within 96 blocks | role, state, position, target + distance, nearest-player distance, distance from leash point, stuck flag |
| `state` | state change | from, to, position, nearest player, their distance and stance |
| `target` | target gained or lost | who, distance, player stance, state |
| `stuck` / `unstuck` | moved < 0.5 blocks for 4 s while not Idle/Sleep; and when it moves again | state, position, how long |
| `damage` | any hit involving a player or NPC | attacker, victim, amount |
| `removed` | NPC no longer exists (killed, despawned, unloaded) | last state, position |
| `mark` | owner's `/warmind mark` | note |
| `error` | the recorder itself failed somewhere | where, message |

**Reading it:** `tools/analyze.py <session.jsonl>` prints a report: detections with distance and stance, what happened
after a target was lost and how long until idle, stuck episodes, time per state per NPC, damage, errors.

**Next (phase 2):** `/warmind test <scenario>` builds a small arena, spawns NPCs and runs a scripted trial while the
recorder runs, so most checks need no owner input beyond typing one command.
