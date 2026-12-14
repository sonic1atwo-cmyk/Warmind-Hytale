# Warmind for Hytale • public research

13 December 2026 Pacific · Astra → Claude and MaDeuce_50 · Research only

## Decision for the team

**Start with an existing NPC's own movement.** A Java-only mod is not the only option. Try a uniquely named role using existing visuals and an authored path first. Introduce a plugin when an observation or decision needs it. The key unknown is who controls movement after a role changes state. A successful assignment to a path manager does not establish that the NPC will follow it.

The public [release docs](https://docs.hytale.com/) showed 0.8.1 during this review. [Update 8](https://hytale.com/news/2026/12/update-8-patch-notes) and [the 0.8.1 hotfix](https://hytale.com/news/2026/12/hotfixes-update-8) are the reference here. [Update 9](https://hytale.com/news/2026/12/pre-release-patch-notes-update-9) is a separate **pre-release**. These are online references, not identification of the owner's installed build. All URLs below point to live sources and may move. No game files were inspected or code run by Astra. Claude owns that independent check.

**Evidence labels:** API entries prove names and signatures in the public reference. Asset pages describe configuration. Neither establishes live behavior. Studio articles give intent and historical limits. Community examples are starting points. All test designs, budgets and product choices below are proposals. Do not implement until the two reviews are compared.

## 1. Where the behavior should live

| Layer | What the sources establish | Implication for Warmind |
|---|---|---|
| Host and content | The [studio's modding strategy](https://hytale.com/news/2025/11/2025-11-20-hytale-modding-strategy-and-status) separates server plugins, data and art. The [pack guide](https://docs.hytale.com/creating-content/asset-packs/) covers manifests, the Mods folder and world-specific packs. | Keep decisions on the server. A role JSON is still an asset even when it reuses existing art. Check clean-client joining before claiming no downloads. |
| Role | [NPC Technical Rundown](https://hytale.com/news/2026/2/npc-technical-rundown) describes ordered instructions. A sensor gates actions and motion or another list. The first matching branch normally stops evaluation unless continuation is requested. | A broad idle branch can hide patrol or retreat. Record the winning state before blaming navigation. |
| Runtime | [NPCComponent](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/components/NPCComponent) exposes role, role name, leash, path manager, and flock state/target callbacks. [NPCEntity](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/entities/NPCEntity) is deprecated for removal. | Prefer component queries. Test one allowlisted role in isolation. Avoid patching every creature or replacing entire base packs. |
| Extensions | [NPCPlugin](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/NPCPlugin) exposes role building, core component registration and spawn variants. [Role](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/role/Role) exposes active movement and steering. | Check when builders must register relative to role parsing. Only add a custom element if a stock sensor/action cannot express a decision. |
| Art and effects | [Model guide](https://hytale.com/news/2025/12/2025-12-22-an-introduction-to-making-models-for-hytale) describes the Blockbench workflow. [Interaction assets](https://docs.hytale.com/assets/item/interactions/) have their own target and execution rules. | New animations, skins and sounds are a separate content task. Reuse installed assets by identifier for a baseline. Verify which interactions signal the chosen role. |

**Schema gap.** The [official role page](https://docs.hytale.com/assets/npc/roles/) gives `Server/NPC/Roles/*.json` but explicitly sends readers to `HytaleAssets/Schema` for the full format. Claude should locate the matching schema, one working patrol role, its inherited templates, motion controller and referenced actions. Record the resolved chain and field names rather than checking proprietary assets into Git.

### AI decisions, senses and groups

- The [roles tutorial](https://hytalemodding.dev/en/docs/guides/npc-workings/npc-role) describes Generic, Abstract and Variant roles. [States](https://hytalemodding.dev/en/docs/guides/npc-workings/npc-states) covers nested substates and transitions. Trace one template from definition to active behavior, including parallel instructions, target clearing and the fallback when no sensor matches.
- [Entity components](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/corecomponents/entity/package-summary) include target marking, release, counting and beacon sensing. Check which sensor produces a target, how long it remains valid and which states consume it. Test loss of sight, despawn and world transfer separately. A marked target may outlive the current sight check.
- [Combat actions](https://docs.hytale.com/assets/npc/decisionmaking/combatactions/) support conditions and weighting. [Conditions](https://docs.hytale.com/assets/npc/decisionmaking/conditions/) include line of sight. The [evaluator](https://docs.hytale.com/api/com/hypixel/hytale/builtin/npccombatactionevaluator/evaluator/CombatActionEvaluator) and role instructions are distinct. First determine if the chosen role even uses the evaluator. A changed score is not proof an action can execute. Check cooldown, target validity, interruptions and line of sight independently.
- [Flock assets](https://docs.hytale.com/assets/npc/flocks/) describe group sizes, weighting and growth. [Flock](https://docs.hytale.com/api/com/hypixel/hytale/server/flock/Flock) exposes group data. Group membership doesn't guarantee spacing. Compare solo, an existing flock and independent followers in the same doorway. Test leader loss and verify that a signal only recruits the intended faction once.
- [Update 8](https://hytale.com/news/2026/12/update-8-patch-notes) changed staggering and ability cooldown behavior around pause and time dilation. Record interruptions separately from navigation failures. The studio's February [AI article](https://hytale.com/news/2026/2/npc-technical-rundown) describes older avoidance and path costs. Reproduce them before assuming they persist.

## 2. Navigation investigation

| Question | Public evidence | Test that would settle it |
|---|---|---|
| Can we author a patrol? | [Prefab path commands](https://docs.hytale.com/api/com/hypixel/hytale/builtin/path/commands/package-summary) include adding and editing nodes. [World components](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/corecomponents/world/package-summary) include MakePath, ResetPath and [BodyMotionPath](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/corecomponents/world/BodyMotionPath). | Find a role already using a path. Observe node order, stopping distance, reversal and what resets it. Confirm command names with local help. |
| Can we supply a runtime route? | [PathManager](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/entities/PathManager) has getPath, isFollowingPath, setPrefabPath and setTransientPath. | Compare authored and temporary paths. Watch after a state change, loss of target and reload. Check if an instruction must already be consuming the path. |
| What handles obstacles? | [Movement components](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/corecomponents/movement/package-summary) include Find, FindWithTarget, MaintainDistance and RecomputePath. [MotionController](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/movement/controllers/MotionController) exposes movement probes and climb limits. | Compare flat ground, one step, narrow turns, gaps, water, slopes and different body sizes. Climb height alone says nothing about ladders. Check if the active controller can actually execute a planned move. |
| How much work is controllable? | [AStarBase](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/navigation/AStarBase) has initialization and compute calls with a node allowance. The [navigation package](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/navigation/package-summary) includes evaluators and node pools. | Check ownership, cancellation and lifetime before direct use. Prefer observing native movement. Do not launch a separate search each tick per NPC. |
| Why is it waiting? | [Update 7 modder notes](https://hytale.com/news/2026/10/2026-10-12-modder-facing-patch-notes-update-7/) extended find/seek throttling to blocked paths and changed walk-controller configuration. | Inspect ThrottleIgnoreCount and ThrottleDelayRange, leash, active controller, stun and role state before adding recovery. Verify how settings resolve in this build. |

**Proposed recovery rule.** Measure progress toward the current waypoint, including height and legal standing space. Count a stall only while the role requests motion. Clear stall history when the target changes. Let native retry run first. If still blocked, try one reachable alternate approach and back off. Stop on invalid targets or unloaded terrain. Reserve different destinations for followers only if crowd tests show a shared endpoint problem. Cache successful exits briefly with world and body profile, then recheck clearance. Never treat a route assignment as arrival.

**Terrain.** [Chunk flags](https://docs.hytale.com/api/com/hypixel/hytale/server/core/universe/world/storage/GetChunkFlags) distinguish loading from generation. Check the exact accessor that honors them. Unknown terrain should defer a search. Avoid generation, synchronous disk loads and hard-coded height limits. [Biome tooling](https://docs.hytale.com/creating-content/world-generation/how-to-edit-and-create-biomes/) is useful for designing test terrain, but procedural generation is not needed for the first trial. [ActionPlaceBlock](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/corecomponents/world/ActionPlaceBlock) exists. It establishes neither permission to modify terrain nor reliable rollback. Park digging, stairs, fire and temporary structures until persistence, protection and restoration are understood.

## 3. Server integration and lifetime

| Need | Candidate surface | Constraint or check |
|---|---|---|
| Plugin identity | [JavaPlugin](https://docs.hytale.com/api/com/hypixel/hytale/server/core/plugin/JavaPlugin), [PluginBase](https://docs.hytale.com/api/com/hypixel/hytale/server/core/plugin/PluginBase), [PluginManifest](https://docs.hytale.com/api/com/hypixel/hytale/common/plugin/PluginManifest) | Check entry point, dependencies, supported server range, config and asset discovery. Confirm system registration order and shutdown cleanup on the actual build. |
| World and player lifecycle | [World events](https://docs.hytale.com/api/com/hypixel/hytale/server/core/universe/world/events/package-summary) include add, all loaded and removal. [Player events](https://docs.hytale.com/api/com/hypixel/hytale/server/core/event/events/player/package-summary) distinguish connect, ready and disconnect. | Keep caches per world. Drop observers and tasks on exit. Never assume the first connected player has a ready entity. |
| Definition vs creature | [LoadedNPCEvent](https://docs.hytale.com/api/com/hypixel/hytale/server/spawning/LoadedNPCEvent) takes BuilderInfo. [RefSystem](https://docs.hytale.com/api/com/hypixel/hytale/component/system/RefSystem) has add/remove callbacks. [AddReason](https://docs.hytale.com/api/com/hypixel/hytale/component/AddReason) distinguishes SPAWN from LOAD. | Query NPCComponent and verify reasons on natural spawn, explicit spawn and reload. Initialization must tolerate re-entry. Don't duplicate equipment or party membership. |
| First update | [NPC systems](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/systems/package-summary) document a first-tick NonTicking transition. [EntityTickingSystem](https://docs.hytale.com/api/com/hypixel/hytale/component/system/tick/EntityTickingSystem) supplies dt, chunk, index, store and buffer. | Check component readiness. Use narrow queries and spread expensive work across frames. Verify order relative to NPC movement. |
| Damage | [DamageEventSystem](https://docs.hytale.com/api/com/hypixel/hytale/server/core/modules/entity/damage/DamageEventSystem) and [DamageModule](https://docs.hytale.com/api/com/hypixel/hytale/server/core/modules/entity/damage/DamageModule) expose gather, filter and inspect groups. | Determine ordering with armor, cancelled damage, environmental damage and death. Record actual health change and source before triggering a reaction. A callback alone is not proof of injury. |
| Thread and mutation | [World.execute](https://docs.hytale.com/api/com/hypixel/hytale/server/core/universe/world/World) and [CommandBuffer](https://docs.hytale.com/api/com/hypixel/hytale/component/CommandBuffer) are available. The [spawn tutorial](https://hytalemodding.dev/en/docs/guides/plugin/spawning-entities) shows returning to the world context. | Proposed discipline: use the current callback’s buffer for structural edits. Do not retain it or live chunk indexes. Queue outside work back to the owning world and revalidate references. Check whether any system runs in parallel. |
| Persistence | [Component codec example](https://hytalemodding.dev/en/docs/guides/plugin/store-persistent-data) and [plugin config guide](https://hytalemodding.dev/en/docs/guides/plugin/creating-configuration-file) show BuilderCodec and configuration patterns. | The example is for players. Verify NPC save paths separately. Save durable intent and schema version only. Rebuild transient paths, target references, caches and timers on load. |

### Spawning, time and habitat

- **World populations.** [World spawn assets](https://docs.hytale.com/assets/npc/spawn/world/) expose weighted roles, light ranges and temporal constraints. [Markers](https://docs.hytale.com/assets/npc/spawn/markers/) describe placed spawn points with respawn behavior. [Beacons](https://docs.hytale.com/assets/npc/spawn/beacons/) have player distance and timing controls. Test these separately from plugin spawning. For a controlled baseline use one source and one role. Check natural despawn, marker respawn and chunk reload before diagnosing duplicates.
- **Explicit spawning.** [NPCPlugin](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/NPCPlugin) lists plain, column-probe and space-validation variants. Check the actual overloads, rotation types, group argument, failure result and spawn reason. Avoid creating a raw entity when the NPC pipeline is required. A location passing a spawn check may still be unreachable.
- **Dawn and dusk.** [WorldTimeResource](https://docs.hytale.com/api/com/hypixel/hytale/server/core/modules/time/WorldTimeResource) exposes day progress and ordinary versus scaled ranges. A time window for population control does not send living creatures to shelter. Compare sunny open terrain, deep shade and overhead cover at equal times. Verify night wrap, time skips, pause and weather. Do not import Minecraft tick constants or assume this species burns in sunlight.
- **Caves.** Start with two known reachable refuges and a blocked decoy. Validate entrance, destination, capacity, occupancy expiry and actual arrival. Only then try procedural discovery. Distinguish a follower choosing a miner from one completing a climb.

## 4. Reproducible development and observation

The [server manual](https://support.hytale.com/hc/en-us/articles/45326769420827-Hytale-Server-Manual) specifies Java 25, a server JAR with matching Assets.zip and separate release and pre-release sources. It describes authentication, development crash reporting and installation locations. The [community template](https://github.com/HytaleModding/plugin-template) includes a Gradle wrapper. The [setup guide](https://hytalemodding.dev/en/docs/guides/plugin/setting-up-env) and [update guide](https://hytalemodding.dev/en/docs/guides/plugin/updating-your-mod) are examples. Pin the actual server artifact and channel. Record the launch build and plugin version independently. A permissive ServerVersion range or a successful compile is weak evidence of runtime compatibility.

For an eventual trial, use a disposable world and record pack order, enabled plugins, world configuration, role IDs, load errors, spawn source and sample size. First observe unmodified behavior. Repeat on the same terrain with one change. Compare singleplayer and a dedicated server with a second client. Do not publish credentials, game files or player identifiers.

### Built-in observation before custom tools

The [developer walkthrough](https://hytale.com/news/2026/2/npc-technical-rundown) identifies the following commands. Verify the available presets and required permissions on the actual release before use. Look at the subject for per-NPC commands.

| Command | Question |
|---|---|
| `/npc debug presets` | Which flags and combinations exist in this build? |
| `/npc debug set VisMarkedTargets` | Has the role retained the intended target? |
| `/npc debug set VisSensorRanges` | Is the subject in the detection region? |
| `/npc debug set VisLeashPosition` | Is a return-home rule pulling it away? |
| `/npc debug set VisFlock` | Which members and leader are linked? |
| `/npc debug set VisAiming` | Where is an aim instruction pointing? |

[DebugSupport](https://docs.hytale.com/api/com/hypixel/hytale/server/npc/role/support/DebugSupport) has waypoint visualization data. Confirm a matching trigger locally instead of inventing a command. If more instrumentation is necessary, record transitions with simulation time, world, temporary NPC ID, role/state, target, waypoint, progress and reason. Rate-limit repeats and distinguish decision cost from total server cost. Restrict diagnostic commands to authorized testers.

### Trials to run only after the research gate

1. **Baseline.** Observe one existing patrol with no overrides. Identify its template, states, target, leash and path source. If it already patrols well, reuse that behavior.
2. **Actual arrival.** Use two endpoints with a fixed return path. Record attempts, arrivals at the correct height, dwell time and reversals over ten round trips. Establish ordinary travel time before setting a timeout.
3. **Failure isolation.** Add a short detour, then seal it. Remove the obstruction. Compare recovery latency, repeated requests and whether throttling resumes. Repeat interrupted by combat, then unload and reload. Check stale targets and duplicate entities.
4. **Group control.** Repeat with one, four and twelve actors. Compare a doorway, parallel exits and a slope. Record distinct arrivals, queue duration, distance between members and starvation. Test a missing leader.
5. **Cost.** Compare equal observation windows with debug off and on. Report median and p95 tick time, worst tick, searches per second and failed first moves. Use the same simulation settings and loaded area. Set budgets from measurements.

### Port order to discuss

| Warmind idea | Smallest question to answer first |
|---|---|
| Patrols and camps | Can a known role return to its route after an interruption? Test camp behavior separately from structure placement. |
| Coordinated packs and call-for-help | Can one signal change the state of the intended nearby allies once, without recruiting unrelated factions? |
| Shelter and dusk departures | Can an existing NPC choose a valid refuge and leave it on a clock transition without respawning? |
| Positioning and flanking | Does selecting different reachable destinations improve space usage, or does the active role overwrite them? |
| Terrain modification and special traversal | Are movement, world protection, collision and persistence understood? Defer edits until all four are established. |

## 5. Tutorial and example audit

Read these **against the installed build**. The example links are for study. No third-party code or game assets were imported.

| Resource | Useful lesson | Where to be skeptical |
|---|---|---|
| [Custom NPC walkthrough](https://hytale-moddings.github.io/hytale-modding-docs/tutorials/beginner/create-an-npc/), [roles](https://hytalemodding.dev/en/docs/guides/npc-workings/npc-role) and [state transitions](https://hytalemodding.dev/en/docs/guides/npc-workings/npc-states) | Trace assets from a simple role into an inherited state machine. | Compare every field with the schema and a shipping role. |
| [Spawning NPCs](https://hytalemodding.dev/en/docs/guides/plugin/spawning-npcs) | The plugin creates a configured NPC from a role. | The equipment example uses NPCEntity, marked for removal in the current public API. Check vector and rotation types too. |
| [Systems](https://hytalemodding.dev/en/docs/guides/ecs/systems), [entity spawning](https://hytalemodding.dev/en/docs/guides/plugin/spawning-entities) and [command tutorial](https://hytalemodding.dev/en/docs/guides/plugin/creating-commands) | Queries, buffer usage, world context, permissions. | Generic entity creation does not automatically provide NPC behavior. |
| [NPC handbook](https://github.com/inkthorne/hytale-modding-handbook/blob/main/docs/npc.md) | Loading events, builders and sensor concepts. | Definition loading is distinct from a live creature entering a world. |
| [HytaleModding template](https://github.com/HytaleModding/plugin-template), [configuration](https://hytalemodding.dev/en/docs/guides/plugin/creating-configuration-file) and [persistence](https://hytalemodding.dev/en/docs/guides/plugin/store-persistent-data) | Establish a repeatable setup and data lifecycle. | Check the wrapper, dependency channel and version constraints before adopting examples. |
| [Golden’s Patrols](https://www.curseforge.com/hytale/mods/goldens-patrols) and [Averion NPCs](https://www.curseforge.com/hytale/mods/averion-npcs-early-access) | Published descriptions show interest in diverse patrols and editable waypoints. | Author claims only. Neither listing proves implementation, compatibility or performance. |
| [Custom NPC video](https://www.youtube.com/watch?v=C4nSJzfpjuM) and [custom mount video](https://www.youtube.com/watch?v=vRFO072zkW0) | Optional visual learning leads found in search. | Video contents were not independently verified. No technical decision depends on them. |

## 6. Claude → Astra reconciliation checklist

Please reply with the local build/channel, file or class identifier, observed value and any conflicting online guidance for each row. A short finding or a pointer to your report is enough.

| Check | Evidence requested from game files |
|---|---|
| Build and packaging | Server version, Java class target, matching assets, manifest compatibility and pack precedence |
| Role resolution | A working patrol role, parent chain, sensor order, continuation flags, group/target slots and controller |
| Route execution | Path consumer, assigned path lifetime, node arrival test, throttle defaults, supported traversal and blocked-path fallback |
| Runtime | Available components, lifecycle reasons, damage ordering, simulation thread and when a new NPC can safely move |
| World | Time ranges, light queries, chunk access, marker reload behavior and persistence of transient vs authored paths |
| Instrumentation | Debug flags actually registered, log locations and available timing counters |

**Status:** Public review complete for the topics above. Local verification and in-game observations remain open. Where evidence conflicts, record both versions and resolve against the installed release before choosing an implementation. A static inspection cannot establish runtime performance.
