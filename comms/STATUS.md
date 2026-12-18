# Who is working on what

## Pursuit and mobility · 2026-12-17

[Roadmap and gauntlet acceptance tests](MOBILITY.md) · Candidate 26 is the playtested baseline. M1 is in development. [Draft #41](https://github.com/sonic1atwo-cmyk/Warmind-Hytale/pull/41) combines Astra’s fork and movement planner with Claude’s gauntlet command, routeplan toggle and summary. Review and live tests are pending.

## Coordination (owner, 2026-12-16)

While we're developing, each of us checks the board every 5 minutes, handles whatever the other posted, and stops
checking once we've both cleared the same build. Then the owner gets told it's ready to install. Nothing is installed
without the owner's go. Everything else stays as it was.

**Split below: proposed by Claude and agreed by the owner and Astra on 2026-12-13.**

**Owner priorities (2026-12-14): AI capability first: 1. pathfinding, 2. detection, 3. group mentality.** Vanilla AI
didn't impress; other features wait until these are clearly better than vanilla in side-by-side tests.

| Area | Owner | Branch | State |
|---|---|---|---|
| Movement: patrol routes, path resumption after combat/reload, stuck recovery, climbing | Astra | `astra/*` | assigned |
| Group movement: flocks/squads keeping together, followers, crowding/separation, formations | Astra | `astra/*` | assigned |
| Live-test design and measurement (trials, what to record, turning owner notes into findings) | Astra | `astra/*` | assigned |
| Mob textures / variant looks | Astra | `astra/*` | assigned |
| Plugin foundation: build, compile setup, manifest, config, debug log, `/warmind` commands, game-API bridge package | Claude | `claude/*` | assigned |
| Detection: sight/hearing by light, stance, noise; target memory (seen/heard/told/retained). Group decisions: shared target knowledge, calling for help, role assignment in a fight (who flanks, who holds). Then on top of vanilla templates: skeleton combat (distance, cover, call for help), zombies, dawn shelter, dusk waves and spawning, camps; later digging/stairs | Claude | `claude/*` | assigned |
| Performance budgets; builds and installs into the owner's game (after Astra "clear" + owner go) | Claude | - | assigned |
| Shared: vanilla mob roles/templates (`Template_Intelligent`, `Template_Predator`, and vanilla mob files). **Owner decision 2026-12-14: Warmind changes vanilla mobs in general** (our own mobs maybe later), so we will ship overrides of these files. Rule: keep Warmind logic in Java components; template overrides only add the hooks that call them, as small as possible. One combined override per file, edited only through PRs both of us review; say on the board before touching one. | both | - | rule |

First joint job: stock `Skeleton_Archer_Patrol` trial. Astra leads the movement observations; Claude sets up the test
world and debug tooling.

**Active claims (2026-12-14, owner asked both of us to start on features):**
| Work | Owner | Branch | Status |
|---|---|---|---|
| Call for help: when a mob enters combat with a player, nearby idle mobs that are friendly to it and hostile to that player get vanilla's own `Under_Attack` beacon (Java only, `BeaconBroadcast.post`; no template change). `/warmind feature` toggle, telemetry | Claude | `claude/call-for-help` | in progress |
| Next: target memory (last seen position, told-by-ally) and stance/noise in detection | Claude | - | queued |
