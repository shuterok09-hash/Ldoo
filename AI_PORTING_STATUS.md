# Porting status and manual audit

Last updated: 2026-12-18  
Target branch: `port/26.2-neoforge`  
Target platform: Minecraft 26.2 / NeoForge 26.2

## Verified build status

The latest combined navigation/configuration batch passed GitHub Actions run [#228](https://github.com/shuterok09-hash/Ldoo/actions/runs/50352446135) on 2026-12-18. It completed the legacy API migration, compiled both Living:Settlements and Recruits, ran available automated tests, built both mod JARs, verified NeoForge metadata in the artifacts, and uploaded them. The run was triggered by commit `c930a5509a58c5c6b57a2e246a04d96836e11135`; the migration step pushed its generated follow-up commit to the port branch. This verifies compilation and packaging, not in-game behavior.

Earlier successful builds include runs [#223](https://github.com/shuterok09-hash/Ldoo/actions/runs/50350858523), [#222](https://github.com/shuterok09-hash/Ldoo/actions/runs/50350513928), [#221](https://github.com/shuterok09-hash/Ldoo/actions/runs/50350180012), and [#220](https://github.com/shuterok09-hash/Ldoo/actions/runs/50349779161).

GitHub Actions run [#185](https://github.com/shuterok09-hash/Ldoo/actions/runs/50316694515), triggered by economy/faction commit `9e53863dac069a402b0408da242443a40619694e`, completed successfully on 2026-12-18.

The run completed all relevant steps:
- `Migrate legacy Forge APIs`
- `Compile Living:Settlements and Recruits`
- `Build both mod jars`
- `Upload mod artifacts`

The migration step pushed follow-up commit `3ef989e6971133ea49640475ebaec294df999e31` to the port branch. This verifies compilation and packaging of the economy/faction group and the earlier source batches present in that branch; it does not verify in-game behavior.

The earlier navigation group also passed the same build pipeline in run [#184](https://github.com/shuterok09-hash/Ldoo/actions/runs/50315138069). The workflow's migration step can commit and push source changes. A concurrency group serializes 26.2 workflow runs and prevents parallel migration jobs from racing to push to the same branch.

## Resolved CI diagnostic

GitHub Actions run [#181](https://github.com/shuterok09-hash/Ldoo/actions/runs/50313317362) initially failed at compilation because two siege-controller source files were missing `net.minecraft.core.BlockPos` imports. The grouped correction is in commit `abee2627c82eb90403d8073e1108251a28ad9002`; replacement build [#182](https://github.com/shuterok09-hash/Ldoo/actions/runs/50313745937) completed successfully, including compilation and packaging of both mods.

## Integrated-server first-save regression — 2026-12-18

A user-provided Minecraft 26.2 client log exposed a startup-only failure that the dedicated-server smoke test did not cover. During `IntegratedServer.initServer()`, Minecraft emits an initial `LevelEvent.Save` before Recruits receives `ServerStartingEvent`. The Recruits managers are therefore not initialized yet. The earlier handlers dereferenced static server/manager fields unconditionally, causing a null-pointer failure during creation of a new singleplayer world.

The initialization guard has been applied to all three Recruits save listeners:
- `RecruitEvents.onWorldSave` checks the saving level's server identity and both player-unit/group managers.
- `ClaimEvents.onWorldSave` checks the server identity and claim manager. Claim manager and server references are also cleared after the matching server stops.
- `FactionEvents.onWorldSave` checks the server identity and faction, diplomacy and treaty managers.

The early pre-initialization save is intentionally ignored because no Recruits SavedData managers have been loaded at that point. Normal world saves after `ServerStartingEvent` continue saving to the Overworld. The Living:Settlements event audit did not find an equivalent `LevelEvent.Save` listener.

The source fix is committed on `fix/26.2-runtime-audit`. Compile, automated tests, JAR packaging and the dedicated-server startup smoke test must pass again. The exact integrated-singleplayer startup path still requires client-side verification; do not mark it as gameplay-tested based on the dedicated-server smoke test alone.

### SavedData identifier case compatibility — 2026-12-18

The first client-world retry passed the early-save stage and then exposed two invalid registry-style identifiers. Minecraft 26.2 validates identifier paths as lowercase:
- The groups SavedData now uses `recruits:recruits_groups`, while retaining `recruitsGroups.dat` as its legacy flat-file migration source.
- The world identity SavedData now uses `recruits:recruits_world_id`, while retaining `recruitsWorldId.dat` as its legacy flat-file migration source.

The other Recruits SavedData identifiers were reviewed and already use lowercase paths. Living:Settlements uses the lowercase default-namespace id `recruitsvillages_factions`. The client log directly confirmed the groups identifier failure; the world identity change is a preventative correction for the same invalid-uppercase pattern. Re-run compile, tests, packaging and server startup after these changes, then verify new singleplayer world creation on a client.

## Recruits AI inventory

The 26.2 source tree contains implementations for the main AI areas, including:

- Recruit entity hierarchy and goal registration.
- Custom path navigation and path-node evaluation.
- Follow-owner, hold-position, move-to-position, wander, mount and dismount behavior.
- Target acquisition and owner/protector target goals.
- Melee, bow, crossbow, musket compatibility, shield use and horseman attack behavior.
- Strategic-fire and patrol attack controllers.
- Siege-engineer compatibility controllers for ballista and catapult integrations.

Presence in the source tree is not the same as verified runtime behavior. These systems still need in-game regression testing.

## Findings from the manual source review

### Follow-owner distance arguments

`RecruitFollowOwnerGoal` accepts `startDistance` and `stopDistance`, and `AbstractRecruitEntity.registerGoals()` passes `300` and `100`. The implementation previously ignored those arguments and hard-coded `9` and `7`, even though the values are compared with `distanceToSqr()`.

The port branch now assigns the constructor arguments to the fields and stops continuing if the cached owner is missing or no longer alive. This restores the caller-provided thresholds without changing the caller or converting squared-distance values.

### Hold-position threshold

`RecruitHoldPosGoal` accepts a `within` argument, but the upstream 1.21.1 implementation also does not use it; the current code uses a small fixed arrival threshold. Do not change this as part of API migration until the intended units and behavior are established. The caller currently passes `32.0F`, so blindly substituting it as a squared-distance threshold would likely change behavior drastically.

### Bow line-of-sight state

`RecruitRangedBowAttackGoal` resets `seeTime` to zero when line of sight is lost, while a later branch checks whether it is below `-60`. The same goal also drops a target as soon as its activation check finds no line of sight. Review this state flow against the original intended behavior before changing it; do not make a speculative timing or combat-balance adjustment.

### Orders and movement group — source audit

The movement-command path was reviewed as one connected system: `CommandEvents`, movement payload handlers, formation helpers, the follow/hold/move goals, and the recruit's synchronized command state.

Two state-integrity issues were corrected in the grouped movement batch:

- `clearHoldPos()` now clears `holdPosVec`, which is the value returned by `getHoldPos()`. Previously it only cleared the separate synchronized accessor, so the effective hold position could survive a clear operation.
- `RecruitMoveToPosGoal` now requires a real destination block before starting or continuing. If the move flag exists without a destination, it clears the invalid flag so the recruit is not left in a no-op movement state.

The earlier `RecruitFollowOwnerGoal` constructor-distance correction is part of this same movement/command workstream. These are source-level corrections; their runtime behavior still needs an in-game test with follow, hold, move-to-position, formation, and save/reload scenarios.

### Targeting and melee group — source audit

The target-selection and attack-eligibility path was reviewed as one connected system: the recruit's periodic target scan, owner/protector retaliation goals, village-defense targeting, melee engagement, and the shared `RecruitEvents.canAttack(...)` checks.

The grouped review corrected three related state/eligibility issues:

- Protected-animal filtering now compares the animal's UUID with the configured protect UUID. The previous comparison checked the protect UUID against itself, which rejected every animal target whenever a recruit had a protect assignment.
- Owner-directed retaliation and village-defense target acquisition now respect passive state (`3`), matching the existing hurt-by and protector target goals.
- Village-defense selection clears its cached candidate before each scan and applies the shared attack-eligibility rules, preventing stale or friendly candidates from being reused.

No ranged-weapon, horseman, or formation behavior was changed in this batch. The source review is not an in-game test; passive-mode transitions, protector behavior, diplomacy/friendly-fire filtering, and village defense still require runtime regression testing.

### Defense, equipment, and mounted-unit group — source audit

The defensive equipment path was reviewed as a connected set: the standard shield goal, optional Epic Knights weapon-blocking goal, shieldman/horseman attribute profiles, and the horse-rider speed controller.

Two active blocking goals previously replaced movement speed with a hard-coded `0.3` after blocking. That is not the configured base value for every recruit class: Shieldman uses `0.25`, and Horseman uses `0.35`. The grouped fix now saves the entity's movement-speed base value when blocking starts and restores that same value when blocking ends or the item-use hand is no longer active. Shield timing and weapon-selection behavior were left unchanged.

The horse-rider controller, horseman mount creation, and mount/dismount goals were also source-audited. No speculative changes were made to cavalry movement or spawn behavior. The source review is not an in-game test; shield restoration for each class, Epic Knights compatibility, horse mounting/dismounting, and leader patrol speed still require runtime regression testing.

### Tactical formations and siege targeting group — source audit

The tactical review covered formation command helpers, the shared strategic-fire goal, siege-engineer target selection, and both ballista and catapult controllers.

The grouped changes address two connected failure paths:

- The two `RecruitCommanderUtil` move-and-hold helpers calculated a per-recruit formation destination but never stored it. They now write the calculated `BlockPos` through `setMovePos()` before enabling the move order; typed formations calculate indices across only the selected unit type.
- Strategic fire could be enabled while a recruit had no selected block position. The Bowman goal now requires a valid position before starting, and ballista/catapult controllers clear their strategic target rather than calling `Vec3.atCenterOf(null)`.

Patrol strategy, ship maneuvering, and siege weapon movement were reviewed without changing range thresholds or tactical balance. This is a source-level correction, not an in-game test; test line/typed formations, invalid strategic-fire commands, and both siege weapons in a loaded world.

### Recruit, patrol, and group persistence — source audit

The persistence path was reviewed across recruit entity NBT, leader patrol routes, army UUID restoration, and saved group data.

The grouped corrections address three round-trip issues:

- Recruit upkeep time is now read from the same lower-camel-case key (`upkeepTimer`) that the save method writes. The previous uppercase-only read returned the default for normally saved recruits; an uppercase fallback is retained for compatibility with any existing nonstandard data.
- Leader route entries now restore their saved waypoint indices. Previously the serialized `Waypoint` and `WaypointItem` indices were ignored, and sparse icon/item entries could shift to the wrong waypoint after reload.
- Group deserialization now restores the `disabled` flag that was already written to NBT.

`NPCArmy` retains recruit UUIDs and resolves them when the leader is loaded; group membership, redirects, owner IDs, route data, waypoint wait times, and the leader's army data were audited as part of this path. This is a source review only; world save/reload must still be tested in-game with non-empty upkeep timers, routes containing gaps in waypoint icons, and groups with a disabled state.

### Path navigation state and cooperative async scheduling — source audit

The custom navigation adapter was compared with the 26.2 `PathNavigation` lifecycle and its `NodeEvaluator` flags.

The navigation-state corrections address these issues:

- The custom `isStuck` field shadowed the private state maintained by the base navigation class; the adapter now delegates movement acceptance, ticking and stuck reporting to the vanilla navigation lifecycle.
- The ground-navigation `canOpenDoors()` accessor now reads the matching evaluator flag instead of incorrectly returning `canPassDoors()`.
- Multi-destination searches remember the target actually selected by the resulting path.
- Stopping navigation cancels pending path work and clears delayed-recomputation state, so a deferred request cannot resurrect a stopped order.
- Floating-point destinations use floor-based `BlockPos.containing(...)` conversion, including negative X/Z coordinates.
- Sailor navigation owns its evaluator/pathfinder per navigation instance. Captains retain one boat-navigation instance across ticks and cancel it when leaving the boat or changing levels.
- `SailorNodeEvaluator.getStart()` falls back to the mob's own bounding box when it is not mounted.

**Cooperative pathfinding is implemented for 26.2.** The old `UseAsyncPathfinding` path used a worker thread with a live `PathNavigationRegion` and a mob-backed `NodeEvaluator`; that was not safe to restore because it could read live level/chunk/entity state off-thread. The port now implements incremental A* searches that process a bounded number of nodes on successive logical server ticks and return an ordinary vanilla `Path` when complete. This avoids cross-thread access to Minecraft world state. It is cooperative scheduling, not background multithreading; the legacy `AsyncPath` subclass cannot be restored because 26.2's vanilla `Path` is final.

The scheduler is connected to ordinary recruit movement and follow-target requests, the recruit-specific ground evaluator, mounted recruit/horse navigation, captain/ship waypoint requests, and callback-based movement controllers that need to inspect completed path nodes.

The queue uses a per-server-tick global node budget, round-robin slices and cancellation when orders change, entities are removed, a mount is left, or the server stops. Requests fall back to vanilla synchronous pathfinding if the cooperative option is disabled or a request cannot be queued. `UseAsyncPathfinding` now preserves the original enabled-by-default setting. `AsyncPathfindingThreadsCount` remains in the config solely for old config-file compatibility; `AsyncPathfindingNodesPerTick` controls the new scheduler budget (default 2048).

This group has passed source compilation and both-mod packaging in GitHub Actions run [#228](https://github.com/shuterok09-hash/Ldoo/actions/runs/50352446135). It is not yet verified in a live Minecraft world. Test crowd load, blocked paths, doors, water, negative coordinates, changing/stopping orders, entity removal, horse riding and boat steering. Compare TPS and movement responsiveness with the setting enabled and disabled.

### Recruitment economy, faction uniqueness and diplomacy — source audit

This group reviewed the connected hire/payment path, noble-villager offers, faction identity checks, recruit-slot reporting and embargo membership.

The grouped corrections address these issues:

- Faction name, display-name and banner uniqueness checks now scan all factions and return on the first match. Previously each loop overwrote its result, so only the last faction was effectively checked.
- The recruit-slot calculation now treats a faction NPC limit of zero as unlimited, matching server-side admission. Previously the server allowed hiring while the client was told that no slots remained.
- Recruit payment now accepts an explicit server-authoritative price for noble trades. Creative players are not charged, and successful hires cannot create a negative currency stack when the player has insufficient inventory currency.
- Noble trade requests now require a nearby, active trader, a trade currently offered by that trader with remaining uses, a valid recruit entity type, and a group owned by the requesting player. The server uses the saved offer price rather than trusting the price sent by the client. A failed hire no longer consumes the trade; missing traders and invalid requests are handled without an exception.
- The noble trade-use counter now consumes an available matching offer rather than decrementing an already exhausted matching entry.
- Embargo declaration checks compare complete faction IDs rather than substring matches, avoiding collisions between IDs where one is contained in another.
- Direct recruit-hire packets now verify the authenticated sender UUID, that the selected group belongs to that sender, and that the nearby recruit is alive, unowned and hireable.

The source review does not replace multiplayer testing. Verify creative/survival hiring, custom recruit currency, full and unlimited faction caps, traders with exhausted offers, villager-based offers, group ownership and faction IDs that share prefixes.

- `AbstractRecruitEntity.isOwnedBy(...)` now compares owner UUID values with `equals` rather than Java reference identity. Companion assignment/unassignment now saves the changed leader UUID immediately through the groups SavedData manager.
- Group ownership transfer now iterates the group's persisted member UUIDs and updates every currently loaded member, rather than only recruits within 100 blocks of the sender. Unloaded recruits retain the existing deferred `needsGroupUpdate` path and reconcile when loaded.
- Assassin count/GUI, GUI aggression and GUI clear-target packets now verify entity ownership against the authenticated player; assassin counts and aggression states are range-checked before applying.
- `MessageSaveTeamSettings` now recomputes edit charges from server-side config and actual field differences. It verifies editing is enabled, constrains display/color/recruit limits, only allows transfer to an existing faction member, and validates changed banners and duplicate display names against saved server factions.
- Team creation now enforces the server's faction-management toggle, blocks creation by a player who is already in a team, and bounds team/display names and unit-color indexes. Embargo packets reject self/empty targets and null managers; faction-wide embargo excludes the declaring faction. Join requests must name an existing faction and match the authenticated sender UUID.
- `FactionEvents.leaveTeam(...)` now handles a scoreboard team whose RecruitsFaction SavedData entry is missing. Leaving the stale team removes the player from the scoreboard and unassigns their recruits without dereferencing a null faction.
### Faction settings and group unassignment — authorization

`MessageSaveTeamSettings` now requires the sender to be the current leader of the matching faction, rejects missing/mismatched faction data and negative client-supplied costs before calling the mutation service. `MessageApplyNoGroup` now checks the authenticated owner and group owner, updates only the saved member UUIDs, clears canonical membership/leader fields, persists and broadcasts the group. Assassin leader packets use the authenticated faction leader and matching scoreboard team because `AssassinLeaderEntity` has no per-player owner UUID field.

### Faction and messenger packet authorization — source audit

Faction member recruitment/removal, NPC roster adjustments, and diplomacy changes now require the authenticated faction leader and the sender's own faction ID. Messenger send/treaty commands require an owned messenger and bounded message/duration values; messenger replies are accepted only from the player named as the messenger's recipient, and treaty replies only for treaty messengers.

A follow-up review closed two additional authorization/accounting gaps:
- `MessageAddPlayerToTeam` now accepts only an online player with a pending join request for that exact faction and no current scoreboard team. This prevents a forged add-player request from pulling a member out of another faction or double-counting someone already in the roster.
- `MessageRemoveFromTeam` resolves online targets through the server player list and requires the target to be in the sender's exact faction. Self-removal through the kick packet is rejected, and the shared removal helper repeats the leader/team checks. The helper also no longer subtracts the leader's recruit count after `leaveTeam()` has already accounted for the removed player's recruits.
- The affected faction identifiers and player-name fields now use bounded packet string decoders.

These are server-source checks only. Multiplayer tests should cover pending-request acceptance, attempts to add an existing member or a player from another faction, attempts to remove a player from another faction, self-removal through the kick packet, and unit counts after a legitimate member removal.

### Serverbound recruit and patrol commands — ownership validation

The remaining leader patrol toggle packets, target-priority packet, and mount/dismount packets now resolve the actual sender and require ownership of the affected entity before mutating it. Numeric patrol/target-priority states are range-checked before enum conversion. Mount selection now matches the requested UUID and allowed mount type together, rather than accepting any nearby small ship or siege engine due to operator precedence.

### Recruit-group command authorization — source audit

Several serverbound group-management packets used client-supplied group/entity UUIDs without consistently checking ownership. A client could attempt to rename/update, merge, split, disband, reassign, or attach a foreign player's groups; the companion-assignment handler also cast an arbitrary nearby living entity to `AbstractLeaderEntity`. Group create/update now requires the authenticated player to own both the incoming and existing group; mutation handlers validate sender/group/recruit ownership; takeover now requires the authenticated team leader and only transfers the selected recruit to that leader; companion handlers search the correct entity type and validate the sender. Nearby group assignment also fixes a UUID-versus-group-object comparison that prevented correct duplicate detection. Validate group creation/edit/transfer/merge/split/disband, nearby assignment, companion assign/unassign, and leader takeover in multiplayer.

### Patrol route packet bounds — source audit

`MessagePatrolLeaderSetRoute` previously decoded both waypoint lists with unbounded `readList(...)`, even though the saved route model already defines a maximum of 512 waypoints. The serverbound decoder now rejects negative or oversized position/wait counts before allocating lists and keeps the existing wire format (VarInt count followed by entries). Validate normal 512-point route loading and malformed-packet rejection in multiplayer.

### Client packet bounds — source audit

`DefendWarMessage` and `RequestWarMessage` previously trusted VarInt list lengths from the client before using them as `ArrayList` capacities. A malformed small packet could therefore request an enormous allocation or send a negative capacity. Both decoders now reject out-of-range counts before allocating and cap group-name lengths; request-war support village counts are separately bounded. Normal UI requests remain unchanged. Validate malformed-packet disconnect handling and normal war/defence selection in a multiplayer test.

### Living:Settlements NeoForge metadata packaging — artifact audit

Inspection of the uploaded JAR showed that the metadata template under `src/main/templates` was not present in the final archive; only the recovered legacy `mods.toml.recovered` file was included. The NeoForge metadata is now also placed under the actual resource source tree at `src/main/resources/META-INF/neoforge.mods.toml`, where the existing `processResources` expansion rule can substitute the 26.2 mod properties. The final artifact must be checked for the expanded `META-INF/neoforge.mods.toml` entry before being shared.

### Recruits server lifecycle — static state cleanup

Recruits kept static patrol-spawner maps keyed by `ServerLevel`, a projectile set, and static player/group managers across an integrated-server stop. A delayed player-leave callback could also run after a new world started and broadcast against the wrong server. Server stopping now saves the managers for the matching server, shuts down the path processor, clears patrol/projectile caches and nulls runtime managers/server references. The delayed broadcast verifies the captured server is still the active instance.

### Server world lifecycle — static runtime state

The server-stop handler already dematerialized villages, but static materialization indexes (`ACTIVE`, entity/villager/worker UUID maps and `LAST_HIRE`) could retain stale UUIDs or old `ServerLevel` references if an entry did not correspond to a currently saved faction. A shared `resetRuntimeState()` now clears those indexes after dematerialization on stop and again before a new server starts. The simulation ticker also resets its interval counter and per-village failure set at startup. Verify by materializing villages, hiring workers, stopping a singleplayer world and opening another world in the same client process.

### Runtime war-state reset — source audit

Live wars, abstract sieges, participant indexes, pending player offers and delayed corpse-cleanup entries are runtime-only static state rather than SavedData. They were not cleared when a new integrated-server instance started in the same client JVM, allowing stale UUID mappings and old `ServerLevel` references to leak between worlds. `WarManager.resetRuntimeState()` now clears those ephemeral collections and counters at `ServerAboutToStartEvent`; saved faction data and battle history are not touched. Verify by starting a siege, leaving the world, opening another world, and confirming no old war markers/offers or stale cleanup references remain.

### Living:Settlements food delivery — source audit

The live-army food-delivery path previously ignored the leftover count returned by each recruit inventory's `addItem()`. When inventories were full, undelivered food disappeared while the worker's XP was still calculated from an assumed recipient count. The delivery path now stores those leftovers in the faction's existing `PendingFood` queue, awards worker XP only for the item count actually accepted by recruit inventories, and retries the pending queue during subsequent live-sync passes so food can be delivered once inventory space becomes available. Both immediate and delayed deliveries now deduct only the amount actually handed to recruits from the village food stock; delayed delivery is capped by available stock so it cannot make the balance negative. This still needs an in-game check with full and partially full recruit inventories, including dematerialize/rematerialize delivery.

### Claims, siege lifecycle and world protection — source audit

The claim path was reviewed across claim-edit payloads, deletion payloads, manager indexes, siege start/cancel events, and block-interaction protections.

The grouped corrections address three issues:

- The standalone `MessageDeleteClaim` server handler called the manager directly and bypassed the moderator/creative check already enforced by the main `MessageUpdateClaim` deletion path. It now applies the same creative-plus-moderator permission requirement before removing a claim.
- A canceled `SiegeEvent.Start` left the claim outside the `isUnderSiege` state, but the detection loop still registered it as an active siege. The caller now checks that the state transition actually succeeded; canceled attempts clear transient parties/speed and are not indexed or broadcast as active.
- Claims are stored and validated against Overworld chunks only, but block break/place, explosions, buckets and block interactions previously looked up those coordinates in the Overworld even when the event occurred in the Nether or End. These handlers now return unless the event belongs to the server Overworld.

The Pre and Post server-tick handlers are intentionally retained together: the old phase-less Forge callback ran at both START and END, and the port keeps that invocation frequency. The source review is not an in-game test; validate claim edit/delete permissions, canceled siege starts with an event listener, and equivalent chunk coordinates across dimensions.

## Next verification tasks

1. Launch a 26.2 client and dedicated server with Recruits installed.
2. Test follow-owner, hold-position, move-to-position, patrol and formation movement, including negative X/Z coordinates, doors, water, obstacles and mounts. Check path stuck reporting, separate door pass/open capabilities, multiple destination selection, and stopping while recomputation is delayed.
3. Test target acquisition, melee, passive-mode transitions, protected animals, village-defense reputation targeting, diplomacy/friendly-fire filtering, bow, crossbow, musket integration (when installed), shieldman/horseman speed restoration, Epic Knights blocking, and horse mounting/dismounting.
4. Test line and typed move-and-hold formations, saved formation positions, strategic fire with and without a selected block, and ballista/catapult targeting and ammunition states.
5. Test patrol/ship maneuvering, captain pathfinding both mounted and unmounted, and siege controllers with and without their optional dependency.
6. Test client/server synchronization and save/reload of recruit state, upkeep timers, equipment, targets, groups, leader armies, waypoint positions/items/waits, faction caps, diplomacy, embargoes, treaties, claims, siege state and commands.
7. Test cooperative path scheduling with `UseAsyncPathfinding=true`: vary `AsyncPathfindingNodesPerTick`, verify round-robin progress under many recruits, and test order cancellation/removal/server shutdown plus mounted and siege-vehicle navigation.
8. Re-run both Gradle build tasks after every source migration batch and record the result here.

## Reporting rule

Keep three states separate: **present in source**, **compiles**, and **tested in-game**. Do not mark an AI or combat feature complete based only on its class existing or the JAR building.
