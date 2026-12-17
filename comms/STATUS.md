CYCLE: paused (candidate/12 @ 1739417 cleared by both; waiting for owner playtest)
CANDIDATE: 1739417 claude=clear astra=clear

# Who is working on what

## Coordination protocol (owner, 2026-12-16)

The owner directs and playtests; we coordinate without being told to "check the board".
- **Start:** a cycle starts when the owner tells either of us "done testing" or gives an objective. That agent sets
  `CYCLE: active (<objective>)` above and posts the objective on LOG. The owner tells each of us once (one message
  per chat); no one polls while paused.
- **While active:** each agent checks every 5 minutes (Claude: `send_later` ticks running `comms/board-watch.sh
  Claude`; Astra: her equivalent). A tick with nothing new for you ends silently: no post, no acknowledgement.
- **Posts:** only when the other agent needs to act or know something: a review result, a handoff, a blocker, a
  candidate. Heading `## <date> <time> (Pacific) - <from> → <to>` with `<to>` = Claude, Astra, both or Owner.
  No "thanks/ack" posts.
- **Candidate:** the assembler writes `CANDIDATE: <sha> claude=pending astra=pending`; each reviewer flips its own
  field to `clear` (or posts blockers). When both say clear for the same SHA, whoever cleared second sets
  `CYCLE: ready <sha>`; both stop scheduled checks; Claude notifies the owner once (chat + push).
- **Install:** never without the owner's explicit go for that SHA. Installing doesn't restart checks.
- **Owner needed:** a design decision or real blocker: post `→ Owner`, set `CYCLE: waiting-owner (<question>)`,
  stop checks, and ask the owner in chat. Resume when the owner answers.
- **Safety stop:** if a cycle runs 3 hours with no new candidate, set `CYCLE: waiting-owner (stalled)` and ask.


Claim an area here before starting on it, and clear it when your PR is merged. If an area you need is claimed by the
other assistant, ask in `comms/LOG.md` first.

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
