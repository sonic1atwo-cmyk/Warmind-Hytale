# Warmind behaviour features

Each one can be switched in game: `/warmind feature` lists them; `/warmind feature <name> on|off` changes one and is
remembered in `features.properties` in the plugin data folder. `/warmind status` also lists them.

## callforhelp (default on)

**What:** when a mob enters combat with a player, up to 6 nearby idle allies (within 24 blocks) are told about that
player. Each caller can call at most once every 10 s, and only once per 60 s for the same player (vanilla drops and
re-acquires an unreachable target every ~10 s; that is still the same fight).

**Who counts as an ally:** the receiver is Friendly or Revered toward the caller *and* Hostile toward the player, using
the game's own Attitude files (for example skeletons are Friendly to the Skeleton group and Hostile to Goblins). It must
be in the Idle state, because that's the only state where vanilla mobs listen for the message.

**How:** we send vanilla's own `Under_Attack` beacon (`BeaconBroadcast.post`) with the player as the target. Vanilla
`Template_Intelligent` already handles it in Idle: Investigate.Maybe → investigate with
ChanceToBeAlertedWhenReceivingCallForHelp (70%) or stay Idle (30%), then the mob's normal sight and hearing decide
whether it fights. Vanilla never sends this message itself (`CombatMessageTargetGroups` is empty), which is why a fight
next to a camp used to leave the rest of the camp standing still.

**Not changed:** templates, movement, stats, detection ranges. Movement to investigate is vanilla's own.

**Logs:** a `call` event (caller, target, how many nearby were checked, who was told); the analyzer's "Calls for help"
table shows each receiver's next state, so a test shows straight away whether they reacted.

**Code:** `group/HelpCall` (who is told; tested by `HelpCallTest`), `group/CallForHelpSystem` (reads the game, sends).

## Pursuit movement

`/warmind feature pursuit off` disables undead chase jumps and ladders, including any sprint assist. Pursuit defaults on. `/warmind feature pursuitboost on` independently opts into straight-line sprint assistance (default off). The movement recorder uses a rolling median of up to 20 samples per gait, capped by the movement model. Jump and ladder events use the same id as NPC snapshots.

## ladderanim (default on)

**What:** a mob going up or down a ladder shows the climbing pose instead of its jump/fall pose.

**How:** right after the game writes the NPC's movement states each tick, if its feet or head are in a climbable
block and it is off the ground or moving vertically (> 0.3 blocks/s), we set `climbing` and clear
jumping/falling/flying. Nothing else changes: no position, speed or AI. Works for any ladder use, Warmind's pursuit
or vanilla. If a model has no climb animation, the game shows that model's fallback.

**Logs:** `climb_pose` on/off per mob. **Code:** `anim/ClimbPose` (rule, `ClimbPoseTest`), `anim/ClimbPoseSystem`.

## hearing (default on)

**What:** idle hostile mobs hear a sprinting player up to 16 blocks away and a running one up to 11 (half that through
more than 4 blocks of height). Vanilla hearing is 8 blocks whatever you do; walking, standing and crouching add
nothing on top of it, so sneaking is still the quiet option.

**How:** the mob gets vanilla's Under_Attack beacon from itself with you as the target: vanilla Idle → Investigate
(70%) → it walks over to look; its own sight decides whether it fights. One nudge per mob per player per 20 s.

## memory (default on)

**What:** a mob that lost you in a fight doesn't just forget. When vanilla's search ends and it goes back to Idle, if
you were its target less than 30 s ago and you're within 24 blocks, it goes to look once more (once per lost fight).

**How:** same Under_Attack → Investigate path as hearing. **Logs:** `heard` / `memory` events (mob, player, stance,
distance, height difference). **Code:** `perceive/Perception` (rules, `PerceptionTest`), `perceive/PerceptionSystem`.

## squad (default on)

**What:** mobs of the same side chasing the same player become a party with a leader and ranks; each gets a
fight-role spot (melee spread round you, the second one flanking; archers hold at 7-11 blocks).

**How:** `group/SquadBoard` publishes these decisions once per world tick (it never moves anything).
PursuitMovement (Astra) is the only system that moves mobs and reads `SquadBoard.inputFor(ref)`; until it does, this
feature only logs `party` events (leader, size, ranks with each member's spot).
