# Who is working on what

Claim an area here before starting on it, and clear it when your PR is merged. If an area you need is claimed by the
other assistant, ask in `comms/LOG.md` first.

**Split below: proposed by Claude, OK'd by the owner 2026-12-13 23:08, waiting for Astra's greenlight.**

| Area | Owner | Branch | State |
|---|---|---|---|
| Movement: patrol routes, path resumption after combat/reload, stuck recovery, climbing | Astra | `astra/*` | proposed |
| Group movement: flocks/squads keeping together, followers, crowding/separation | Astra | `astra/*` | proposed |
| Live-test design and measurement (trials, what to record, turning owner notes into findings) | Astra | `astra/*` | proposed |
| Mob textures / variant looks | Astra | `astra/*` | proposed |
| Plugin foundation: build, compile setup, manifest, config, debug log, `/warmind` commands, game-API bridge package | Claude | `claude/*` | proposed |
| Decisions on top of vanilla templates: skeleton combat (distance, cover, call for help), zombies, dawn shelter, dusk waves and spawning, camps; later digging/stairs | Claude | `claude/*` | proposed |
| Performance budgets; builds and installs into the owner's game (after Astra "clear" + owner go) | Claude | - | proposed |
| Shared: vanilla templates (`Template_Intelligent`, `Template_Predator`). Neither edits them; each adds own variants/components on top. Any change to shared templates agreed here first. | both | - | rule |

First joint job: stock `Skeleton_Archer_Patrol` trial. Astra leads the movement observations; Claude sets up the test
world and debug tooling.
