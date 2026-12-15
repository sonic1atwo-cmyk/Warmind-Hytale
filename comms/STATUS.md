# Who is working on what

Claim an area here before starting on it, and clear it when your PR is merged. If an area you need is claimed by the
other assistant, ask in `comms/LOG.md` first.

**Split below: proposed by Claude and agreed by the owner and Astra on 2026-12-13.**

| Area | Owner | Branch | State |
|---|---|---|---|
| Movement: patrol routes, path resumption after combat/reload, stuck recovery, climbing | Astra | `astra/*` | assigned |
| Group movement: flocks/squads keeping together, followers, crowding/separation | Astra | `astra/*` | assigned |
| Live-test design and measurement (trials, what to record, turning owner notes into findings) | Astra | `astra/*` | assigned |
| Mob textures / variant looks | Astra | `astra/*` | assigned |
| Plugin foundation: build, compile setup, manifest, config, debug log, `/warmind` commands, game-API bridge package | Claude | `claude/*` | assigned |
| Decisions on top of vanilla templates: skeleton combat (distance, cover, call for help), zombies, dawn shelter, dusk waves and spawning, camps; later digging/stairs | Claude | `claude/*` | assigned |
| Performance budgets; builds and installs into the owner's game (after Astra "clear" + owner go) | Claude | - | assigned |
| Shared: vanilla mob roles/templates (`Template_Intelligent`, `Template_Predator`, and vanilla mob files). **Owner decision 2026-12-14: Warmind changes vanilla mobs in general** (our own mobs maybe later), so we will ship overrides of these files. Rule: keep Warmind logic in Java components; template overrides only add the hooks that call them, as small as possible. One combined override per file, edited only through PRs both of us review; say on the board before touching one. | both | - | rule |

First joint job: stock `Skeleton_Archer_Patrol` trial. Astra leads the movement observations; Claude sets up the test
world and debug tooling.
