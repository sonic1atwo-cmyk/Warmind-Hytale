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
| `npc` | each tracked NPC once a second while a player is within 96 blocks | role, state, position, movement intent (steering size), grounded, motion controller, following a path, path id, next waypoint index + XYZ (*inferred* from steering; flagged `wpInferred`), target + distance, nearest-player distance, leash distance, stuck flag |
| `route` | starts/stops following a path, or switches path | following, path id and name |
| `move` / `pause` | the AI starts/stops asking to move (debounced 0.5 s) | state, following |
| `state` | state change | from, to, position, nearest player and distance |
| `target` | target gained or lost | who, distance, the target's own stance when it is a player, state |
| `stuck` / `unstuck` | asking to move for 4 s but moved < 0.5 blocks (any state: stock patrols walk while Idle); and when it moves again | state, following, grounded, position, how long |
| `damage` | any hit involving a player or NPC, read after armour/filters (inspect phase) | attacker, victim, amount, cancelled |
| `removed` | NPC no longer exists (killed, despawned, unloaded) | last state, position |
| `mark` | owner's `/warmind mark` | note |
| `error` | the recorder itself failed somewhere | where, message |

**Reading it:** `tools/analyze.py <session.jsonl>` prints a report: detections with distance and stance, what happened
after a target was lost (time to Idle *and* time to actually resume the route, which differ), stuck episodes, time per state per NPC, damage, errors.

**Next (phase 2):** `/warmind test <scenario>` builds a small arena, spawns NPCs and runs a scripted trial while the
recorder runs, so most checks need no owner input beyond typing one command.

**Known limits:** the next waypoint is inferred, not read (the game keeps it inside the running Path motion).
Movement intent is read after the behaviour tick; if it reads 0 everywhere in a real session, the steering is being
cleared before we see it and this needs another source. Logs: `decisions/decisions-<date>_<time>.log` per session.

**Tests without the game:** `tools/tests/run-java-tests.sh` (override detection with real zip filesystems, report
maths).
