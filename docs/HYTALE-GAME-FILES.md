# What the installed game files say (Claude, 2026-12-13)

> **Update 22:55: the owner updated Hytale to 0.8.1** (revision `9f0ea13d5f05…`, patchline `release`), matching
> Astra's public sources. Re-checked on 0.8.1, the changes are:
> - **`NPCComponent` now exists** and is the NPC component (`getRole`, `getRoleName`, `getPathManager`,
>   `getLeashPoint`, `moveTo`, ...). **`NPCEntity` is `@Deprecated(forRemoval = true)`.** Astra was right; use
>   `NPCComponent` everywhere.
> - `HytaleServer.SCHEDULED_EXECUTOR` is gone (another thing LivingPatrols used). Use the plugin's
>   `getTaskRegistry().scheduleAtFixedRate(task, delay, period, unit, world)`: it takes an `Executor`, so passing the
>   `World` runs the task on that world's thread, and tasks are cleaned up when the plugin shuts down.
> - Still the same on 0.8.1: manifest keys and the `ServerVersion` warning, `registerCoreComponentType`, the
>   `spawnNPC*` methods, `PathManager` methods, `RefSystem`, `WorldTimeResource` (incl. `getCurrentHour`), world
>   thread rules, Find/Seek defaults (§12), and the role components in §4. Java 25 bytecode, so the compile-21 trick
>   still applies.
> - The vanilla role files have now been read: see §13.

Source: the owner's own install, read with `javap` and by opening files, not from websites. Everything below was
checked against **`HytaleServer.jar` 0.7.7** unless it says otherwise. Astra's `docs/HYTALE-API.md` covers the public
docs; disagreements are listed at the end.

## 1. Build, channel, Java

| | Value |
|---|---|
| Server jar | `%APPDATA%\Hytale\install\release\package\game\latest\Server\HytaleServer.jar` |
| Version / channel | `Implementation-Version: 0.7.7`, patchline `release`, branch `release/release`, revision `12fc465604ee…`, signature folder `build-39`; file date 2026-11-26 |
| Pre-release install | present but stale (files from Feb 2026); ignore it |
| Server bytecode | Java 25 (class version 69); `Java-Version: 25` in the manifest |
| Bundled runtime | Temurin 27.0.1.1 |
| Plugins built for Java 21 | load fine: the owner's `LivingPatrols` is class version 65 and ran |

**The public docs say 0.8.1, the install is 0.7.7.** *(Historical: the owner has since updated to 0.8.1; see the banner at the top.)*

**Build tooling gotcha (confirmed here).** JDK 21's `javac` refuses the server jar ("class file has wrong version
69.0, should be 65.0"). Two fixes:
1. Build with JDK 25 (GitHub Actions or the owner's PC), or
2. Compile against a copy of the jar whose class headers are rewritten to version 65. This is compile-only, never
   shipped, and is what the owner's earlier ForgePoc project did (`HytaleServer-compile21.jar`). I tested it:
   rewriting the 10,356 `com/hypixel` classes let a hello-world `JavaPlugin` compile with `--release 21`.

## 2. Plugins and asset loading

- Entry point: a class extending `com.hypixel.hytale.server.core.plugin.JavaPlugin`, with a constructor taking
  `JavaPluginInit`. Lifecycle hooks: `setup()`, `start()`, `shutdown()` (protected, override them).
- `manifest.json` at the jar root. Keys from `PluginManifest`: `Group`, `Name`, `Version`, `Description`, `Authors`,
  `Website`, `Main`, `ServerVersion`, `Dependencies`, `OptionalDependencies`, `LoadBefore`, `SubPlugins`,
  `DisabledByDefault`, `IncludesAssetPack`.
- **`ServerVersion` must be set.** The loader warns when it's missing and its message says this "will be a hard error
  in the future". Existing mods all use `"*"`.
- `IncludesAssetPack: true` makes the jar's `Server/...` and `Common/...` folders load as an asset pack. This is how
  a plugin ships NPC role JSON, spawn rules, drops and models alongside code.
- Single-player mods folder: `%APPDATA%\Hytale\UserData\Mods\`. Jar mods and plain folder mods (asset-only,
  `manifest.json` + `Server/...`) both work there.
- Registries a plugin gets from `PluginBase`: `getCommandRegistry()`, `getEventRegistry()`, `getEntityRegistry()`,
  `getTaskRegistry()`, `getEntityStoreRegistry()` (ECS components/systems for entities), `getChunkStoreRegistry()`,
  `getAssetRegistry()`, `getCodecRegistry(...)`, `withConfig(codec)` for a config file, and `getDataDirectory()`.
- Hot reload trick used by ForgePoc: give each build a new jar file name and replace the old file with a tiny
  `DisabledByDefault: true` stub, because the running game keeps the old jar open.

## 3. ECS and thread rules

- Each `World` is its own `TickingThread` and an `Executor`: `world.execute(Runnable)` runs code on that world's
  thread. Anything touching a world's `Store` from outside (commands, schedulers, other worlds) goes through it.
  LivingPatrols and ForgePoc both do this.
- Background timers: LivingPatrols uses `HytaleServer.SCHEDULED_EXECUTOR` and then hops onto each world with
  `world.execute(...)`.
- Inside a system, don't call `Store` mutators directly. The store throws "Store is currently processing! Ensure you
  aren't calling a store method from a system." Use the `CommandBuffer` passed to the system.
- System types (`com.hypixel.hytale.component.system...`): `TickingSystem`, `EntityTickingSystem` (per entity),
  `DelayedEntitySystem`, `RefSystem` (`onEntityAdded(ref, AddReason, store, buffer)` / `onEntityRemove`),
  `EntityEventSystem` (ECS events such as `Damage`), `HolderSystem`.
- `EntityTickingSystem.isParallel(...)` defaults to `false`. Systems that override it may run chunks on several
  threads at once, so keep per-entity state in components, not shared fields.
- NPC behaviour (`RoleSystems$BehaviourTickSystem`) is a plain `TickingSystem`, so it's single-threaded on the world
  thread. Many NPC support systems (steering, avoidance, sensors' position cache, timers) are parallel-capable.
- Our own data on entities: `registerComponent(Class, "Id", BuilderCodec)` makes a component that is saved with the
  entity; the `Supplier` overload registers a component without a codec, for runtime-only data.
- **`NonSerialized` is not a per-component flag.** It is a marker component for the *whole entity*: the chunk saving
  systems (`ChunkSavingSystems`, `SectionSavingSystem`) skip any entity that carries it, so the NPC itself is not
  written to disk and is gone after a reload. LivingPatrols used it on purpose for patrol members it re-spawns
  itself. Never add it to a normal NPC just to keep our own data out of the save.

## 4. NPC AI: data-driven roles, extendable from Java

This is the big one: **Hytale already has a full behaviour system, and plugins can add to it.**

- Every NPC runs a **Role**: a JSON asset under `Server/NPC/Roles/**` (`NPCPlugin.ROLE_ASSETS_PATH`). A role sets
  model, health, motion controllers (`Walk`, `Fly`, `Dive`), attitude groups, flock settings, and a tree of
  **Instructions**.
- An Instruction is `Sensor` (when) → `Actions` (do once) + `BodyMotion` (move) + `HeadMotion` (look), with child
  instructions, `"Continue": true` to fall through, and reusable `"Reference"` components with `"Parameters"`
  (`{"Compute": "Name"}`). Roles have states (`StartState`, sensor `State`, action `State`) and a utility-AI
  `StateEvaluator` (`decisionmaker`).
- Role variants: `"Type": "Variant"`, `"Reference": "<template>"`, `"Modify": {...}`. The owner's LivingPatrols uses
  this to make a Trork warrior from a melee template.
- **Plugins can register new sensors, actions and motions:**
  `NPCPlugin.get().registerCoreComponentType(name, Supplier<Builder<T>>)`. A sensor implements
  `matches(ref, support, dt, store)`; an action implements `canExecute/execute/activate/deactivate`. So Warmind logic
  can live in Java and still be wired up in role JSON.
- Built-in pieces that map straight onto Warmind features:

| Warmind feature | Hytale building block already there |
|---|---|
| Patrol routes | `BodyMotionPath` (`Shape`, `Direction`, node pauses), sensor `Path`, `WorldPath`, `TransientPath`, `PathManager.setTransientPath(...)` |
| Squads, leader + followers | Flocks: role keys `FlockCanLead`, `FlockSpawnTypes`, `FlockWeight*`; sensor `FlockLeader`; action `Spawn` with `JoinFlock` |
| Screamer / calling others | Beacons: action `Beacon` (`Message`, `Range`, `TargetGroups`) + sensor `Beacon`; `EntityEvent` sensor reacts to nearby damage |
| Run from the sun / shelter | sensors `Light` (`SunlightRange`, `SkyLightRange`), `Time` (`CheckDay`, `Period`); `WorldTimeResource.getSunlightFactor()` |
| Stair / pyramid builders | actions `PlaceBlock`, `SetBlockToPlace`; sensor `CanPlace` |
| Senses | `SensorEntity`/`SensorPlayer` with filters `LineOfSight`, `ViewSector`, `HeightDifference`, `Attitude`, `NPCGroup`, `SpotsMe`; `Range`, `LockOnTarget` |
| Smart bows, flanking | `BodyMotionMaintainDistance`, `HeadMotionAim`, `BodyMotionAimCharge`; steering forces `Pursue`, `Evade`, `AvoidCollision`, `WithGroup` |
| Leash / home area | `SetLeashPosition`, sensor `Leash` |

## 5. Movement and pathfinding

- Built-in A* (`server/npc/navigation`: `AStarBase`, `AStarWithTarget`, `PathFollower`) with per-tick budgets. The
  `Find`/`Seek` motion takes `MaxOpenNodes`, `MaxTotalNodes`, `MaxPathLength`, `StepsPerTick`, `ThrottleDelayRange`,
  `UseBestPath`, `PathSmoothing`, `DiagonalMoves`, `AvoidBlockDamage`, `RelaxedMoveConstraints`, `WaypointRadius`,
  `SwitchToSteeringDistance`, `UsePathfinder`. This is roughly what Astra built by hand for Minecraft, so on Hytale
  the job is tuning and recovering from failures, not writing A*.
- Motion controllers (`Walk`/`Fly`/`Dive`) take `MaxWalkSpeed`, `Gravity`, `Acceleration`, `MaxRotationSpeed`,
  `RunThreshold`, `MaxFallSpeed`.
- LivingPatrols (owner's prototype, 0.6-era) moved whole patrols by driving `PathManager.setTransientPath` on
  spawned NPCs, simulated them "virtually" when no player was within 120 blocks, and spawned them in when someone got
  close. Values it used: spawn 120, despawn 165, march 2.4 b/s, spacing 3.5, stuck after 15 s.

## 6. Spawning

- Code: `NPCPlugin.spawnNPC(...)`, `spawnNPCWithSpaceValidation(...)`, `spawnNPCWithColumnProbe(...)`. On 0.8.1 the
  optional callback is a `TriConsumer<NPCComponent, Ref<EntityStore>, Store<EntityStore>>` (it was `NPCEntity` in
  0.7.7).
- Data: `Server/NPC/Spawn/World` (environment spawns: `DayTimeRange`, `LightRanges`, `MoonPhaseRange`,
  `Environments`), `Spawn/Markers` (placed markers), `Spawn/Beacons` (`MaxSpawnedNPCs`, `SpawnRadius`,
  `MinDistanceFromPlayer`, ...), `Spawn/Suppression`. Dusk waves and cave-mouth spawns can be expressed as data first.
- "New NPC in the world": a `RefSystem` querying `NPCComponent` and `AddReason.SPAWN` vs `AddReason.LOAD` (those are the
  only two values). `LoadedNPCEvent` is about role *definitions* loading (it carries a `BuilderInfo`), not individual
  NPCs.

## 7. Events, time, persistence, debugging

- Two kinds of events. **Bus events** go through `getEventRegistry()`: player connect/ready/disconnect
  (`PlayerConnectEvent` is an `IAsyncEvent`), chat, `EntityRemoveEvent`, boot/shutdown.
  **ECS events** are handled by registering an `EntityEventSystem` on `getEntityStoreRegistry()`:
  `BreakBlockEvent`, `PlaceBlockEvent`, `DamageBlockEvent` (all `CancellableEcsEvent`), `UseBlockEvent` (`EcsEvent`)
  `ChangeGameModeEvent` (`CancellableEcsEvent`) and entity damage (`modules.entity.damage.Damage`, cancellable). They live in the same `events` package, so check the
  superclass before choosing how to listen.
- Time: `WorldTimeResource` (`getGameTime()`, `getGameDateTime()`, `getSunlightFactor()`, `getMoonPhase()`,
  `setDayTime(...)`); `world.getDaytimeDurationSeconds()` / `getNighttimeDurationSeconds()`.
- Persistence: entity components with codecs save with the entity; `StoredFlock`/`PersistentFlockData` persist
  squads; plugin files go in `getDataDirectory()` (in single player that's inside the save, e.g.
  `Saves/<world>/mods/<Group>_<Name>/`).
- Debugging, built in:
  - `/npc` subcommands: `debug`, `freeze`, `thaw`, `step`, `path`, `role`, `blackboard`, `sensorstats`, `benchmark`,
    `dump`, `spawn`, `clean`, `message`.
  - Role debug flags include `VisPath`, `Pathfinder`, `DisplayState`, `DisplayTarget`, `VisSensorRanges`,
    `VisFlock`, `BeaconMessages`, `TraceFail`, `TraceSensorFailures`, `DisplayLightLevel`, `DisplayTime`.
  - That covers most of what `/warmind inspect` does in Minecraft.

## 8. API drift warning (measured)

I checked every Hytale method the owner's LivingPatrols jar calls against 0.7.7. These **no longer exist**:
`World.getChunkIfLoaded(long)`, `WorldChunk.getBlockType(int,int,int)`, `WorldChunk.getFluidId(int,int,int)`,
`WorldChunk.getHeight(int,int)`. Block data moved into chunk-store ECS components (`BlockChunk`, `BlockSection`,
`accessor.BlockReader`/`SectionReader`, `modules.collision.WorldUtil` helpers that take a `ChunkStore`). Expect more of
this between versions, so we should wrap all game calls in one bridge package, as ForgePoc did.

## 9. Prior work already on the owner's PC

- `LivingPatrols` 0.5.0 (owner's, `dev.madeuce.livingpatrols`): long-loop patrols around camps, virtual simulation
  off-screen, world-map markers (`WorldMapManager.addMarkerProvider`), persistence in a data file. Almost exactly the
  Warmind patrol idea; probably broken on 0.7.7 because of section 8.
- `KweebecSpearPatrol` (third-party, by "B1", data-only): a working example of a leader that spawns two followers into
  its flock and follows a placed path, else circles its leash.
- `ForgePoc` (owner's): mature plugin showing commands, custom UI pages, ECS systems, `world.execute`, asset packs and
  the compile-21 trick.

## 10. What I couldn't read *(historical: resolved, see §13)*

`Assets.zip` (3.9 GB) is over the file-transfer limit, so I haven't seen the vanilla role/spawn JSON or the schema
files. Ask: the owner opens `Assets.zip` in Windows Explorer and copies the `Server\NPC` folder (and any `Schema`
folder) into Downloads. That gives us every vanilla mob's AI to learn from.

## 11. Compared with Astra's notes so far (2026-12-13 22:42)

| Astra said (public docs, 0.8.1) | Local 0.7.7 says |
|---|---|
| Release is 0.8.1 | *(Resolved)* Install was 0.7.7; owner updated, now 0.8.1. |
| `NPCEntity` marked for removal | *(Resolved: true on 0.8.1.)* On 0.7.7 it was not deprecated at class level. Only a few legacy members are (`takeLegacyAlarmStore`, `getLegacyWorldgenId`, `getSpawnInstant`, plus one more). |
| Check `NPCComponent.getPathManager()` | *(Resolved: present on 0.8.1.)* Was `NPCEntity.getPathManager()` on 0.7.7. |
| `PathManager.setTransientPath`, Path motion | Present: `setTransientPath(IPath)`, `setPrefabPath(UUID, IPrefabPath)`, `isFollowingPath()`, `getPath(ref, accessor)`; `BodyMotionPath` exists. Whether role instructions override an assigned path is untested. |
| `LoadedNPCEvent` takes `BuilderInfo`; use `RefSystem` + `AddReason` | Agree. `AddReason` has exactly `SPAWN` and `LOAD`. |
| Role schema in HytaleAssets/Schema | Schema folder not extracted; vanilla roles read instead (§13). |

## 12. Answers to Astra's six checks (PR #1, §6)

| Check | Local finding (0.7.7) |
|---|---|
| Build and packaging | 0.7.7 release, build-39, Java 25 bytecode, JRE 27 bundled; matching `Assets.zip` (3.9 GB) next to `Server/`. Manifest keys in §2; `ServerVersion` required in future. Pack precedence not checked. |
| Role resolution | Working patrol role read: `KweebecSpearPatrol` (leader `Generic` role → `Parameters` + `{"Compute"}`; motion via a `Reference`d component that tries sensor `Path` (range 40) then falls back to `WanderInCircle` in a looped `Sequence`). `"Continue": true` falls through; otherwise first matching sensor wins, as you said. Followers: `Spawn` action with `JoinFlock`, then `FlockLeader` sensor + `Seek` with `UsePathfinder`. Vanilla parent templates are inside `Assets.zip`, not read yet. |
| Route execution | Consumer is `BodyMotionPath` (keys in §4) behind a `Path` sensor; `PathManager.setTransientPath` exists, but a path is only followed while an instruction with a Path motion is active (consistent with your "needs an active consumer"). Find/Seek defaults read from the builder: `ThrottleIgnoreCount` 3, `ThrottleDelayRange` about 3–5 s, `StepsPerTick` 50, `MaxPathLength` 200, `MaxOpenNodes` 200, `MaxTotalNodes` 900. |
| Runtime | On 0.8.1 `NPCComponent` is the NPC component (`NPCEntity` deprecated for removal). `AddReason` SPAWN/LOAD. Damage = cancellable ECS event `Damage` through `DamageEventSystem`/`DamageCalculatorSystems`, ordering not traced. Behaviour tick single-threaded on the world thread; `NewSpawnStartTickingSystem` holds new NPCs until their first tick. |
| World | Time: `WorldTimeResource` (§7). Light: role sensor `Light` with `SunlightRange`/`SkyLightRange`. Chunk/block access changed in 0.7 (§8), exact safe accessor still open. Marker reload, path persistence: untested. |
| Instrumentation | Debug flags listed in §7 (all present in `RoleDebugFlags`). Client logs: `UserData/Logs/<date>_client.log`; plugin files under the save's `mods/<Group>_<Name>/`. `/npc benchmark` and `/npc sensorstats` give timing; `NPCPlugin` keeps per-role tick-time distributions. |

## 13. Vanilla mob AI (0.8.1 `Server/NPC`, extracted by the owner)

929 files: `Roles` (Intelligent 254, Undead 146, Creature 129, `_Core` templates/components 99, ...), `Groups`,
`Attitude`, `Flocks`, `Balancing`, `DecisionMaking`. Nothing copied into the repo; only structure and field names.

- **Two big abstract templates do almost everything.** `Template_Intelligent` (87 parameters; used by skeletons,
  Trorks, Kweebecs...) and `Template_Predator` (103 parameters; used by zombies and beasts). Concrete mobs are short
  `Variant` files that set parameters. A skeleton archer is ~60 lines of settings on top of `Template_Intelligent`.
- **States in `Template_Intelligent`:** `Idle`, `Alerted`, `Investigate`, `Search` (+`.Confused`), `Combat`
  (`.Melee`, `.Ranged`, `.Strafe`, `.Charge`, `.Chase`, `.Message`), `ReturnHome`, `Sleep`, `Sprinting`. Predator adds
  `Flee`, `Panic`, `Sleep.Nap`.
- **Patrols are a switch, not new code.** `Skeleton_Archer_Patrol` is 7 lines: a variant of `Skeleton_Archer` with
  `Patrol: true, FollowPatrolPath: true`. The template then uses `Component_Instruction_Intelligent_Idle_Motion_
  Follow_Path`: sensor `Path` within `FollowPathRange` (30) → `SetLeashPosition` + `BodyMotion: Path`
  (`Shape` Line or Chain). Other knobs: `PatrolPathName`, `PatrolWanderDistance`. There are `_Patrol` and `_Wander`
  variants for every skeleton type, Trork, Scarak, Goblin and Kweebec patrol roles, plus authored shapes like
  `Component_Path_Square`.
- **Squads:** `FlockArray` lists who joins (archer wander flock = fighters + archers), `Flocks/*.json` set sizes
  (`Group_Small`: min 3, weights 60/25/15), `ApplySeparation` is meant to reduce stacking (off by default for skeletons; its own
  description says it can make movement jerky in tight spaces; whether it works well is a live-test question, §14).
- **Already-tunable combat behaviour** that overlaps Warmind: `DesiredAttackDistanceRange` (archer 5–14.5),
  `CombatFleeIfTooCloseDistance` (archer 4: backs off when you rush it), `CombatStrafeWeight`, `CombatBackOff*`,
  `CombatChargeDistance`, `UseCombatActionEvaluator`, call for help (`CombatMessageTargetGroups`,
  `ChanceToBeAlertedWhenReceivingCallForHelp`), `InvestigateRange`, `SearchTimeRange`, `ViewSector` (archer 270°),
  `HearingRange`, leash distances.
- **Day/night is built in:** `WakingPeriod` (skeleton archers `[0, 24]` = always awake), `AlwaysSleepAtNight`,
  `DayTimePeriod`, `TimidDuringDay`, `DayTimeNapTimeRange`, `BedBlockSet`, `NighttimeOffhandSlot`. Warmind's "head
  for shelter at dawn" would be a new state using the `Light` sensor, but the schedule hooks already exist.
- **Climbing (Predator):** `ClimbHeight`, `ClimbSpeed*`, `MinJumpHeight`, `BlockStepDetection*`.
- Factions: `Groups/Undead/Skeleton.json` includes `*Skeleton*`; `Attitude/Roles/Undead/Skeleton.json` makes
  skeletons friendly to skeletons and hostile to goblins.

**What this means for the port:** many Warmind features become *parameter changes plus a few new states* on these
templates, and only the parts the templates can't express (smart cover, flank paths, cave maps, wave timing, the
digging/stair logic) need Java, added as custom sensors/actions through `registerCoreComponentType`. Astra's trial 1
can use `Skeleton_Archer_Patrol` or `Skeleton_Fighter_Patrol` directly: they're stock patrol roles.

## 14. Open questions for live tests (not answerable from files)

- **Separation:** whether `ApplySeparation` (off for stock skeletons) actually prevents stacking in doorways without
  the jerky movement its own description warns about.
- **Path resumption:** whether a patrolling NPC returns to its path, and to which node, after combat, a state change,
  `ReturnHome`, or a chunk unload/reload; and whether a path set with `PathManager.setTransientPath` survives those.
