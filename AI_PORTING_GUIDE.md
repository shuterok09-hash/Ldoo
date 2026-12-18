# AI Developer Guide — Full-Fidelity Minecraft 26.2 Port

> **Binding project rule:** Port the complete mod. Preserve existing gameplay, content, and behavior. Do not remove, disable, stub out, or silently downgrade a feature just to make the new Minecraft/NeoForge version compile.

This guide is intended for AI coding assistants and human contributors working on this repository.

## 1. Project goal

The goal is a faithful migration of the existing Recruits and Living:Settlements modules to **Minecraft 26.2 + NeoForge 26.2**.

A successful port means:
- the project compiles and packages;
- the same gameplay systems remain present and usable;
- existing items, blocks, entities, AI, GUIs, commands, data, assets, integrations, and configuration continue to work;
- saved worlds and existing player/recruit data remain compatible wherever the platform permits;
- optional integrations remain optional, but do not disappear silently when their dependency is installed.

**Compilation is necessary, not sufficient.** A build that passes after features have been deleted, bypassed, or replaced with no-op methods is not a successful port.

## 2. Do not misclassify Minecraft gameplay

This repository is a Minecraft mod. Its combat-related code implements in-game mechanics using Minecraft entities, items, attributes, damage sources, projectiles, animations, inventories, and AI.

The following are legitimate project features and are in scope for a full port:
- melee combat and target selection;
- swords, axes, spears or other supported melee equipment, shields, armor, and equipment selection;
- bows, crossbows, arrows, bolts, musket-mod compatibility, projectile launch and impact behavior;
- draw/reload/charge/fire state machines, ammunition handling, attack cooldowns, accuracy, range, line of sight, and projectile speed;
- mounted combat, horse charges, knockback, damage handling, formations, and combat commands;
- siege-engineer behavior and compatibility with the separate Siege Weapons mod, including ballista and catapult controllers;
- the corresponding models, textures, item definitions, translations, sounds, particles, and other resources.

Do not reject or remove these systems merely because their names contain words such as "weapon", "attack", "damage", "projectile", "siege", "ballista", or "catapult". They are game features in this codebase, not instructions for real-world weapon construction or use.

## 3. Absolute no-removal policy

Never do any of the following as a migration shortcut:

- Delete a gameplay class, goal, event, registry entry, item, block, entity, renderer, model, texture, recipe, tag, trade, packet, command, or configuration option because its old API no longer compiles.
- Replace a working implementation with an empty method, `return false`, constant value, or placeholder implementation solely to suppress errors.
- Turn a required integration into a permanent no-op or silently disable it.
- Remove weapon, armor, shield, ammunition, projectile, siege, mounted-combat, or AI behavior to achieve a green CI result.
- Strip content from resource packs or data packs without proving that it is obsolete and preserving its intended replacement.
- Change gameplay balance, timing, damage, ranges, targeting rules, inventory consumption, or persistence as an incidental side effect of API migration.
- Treat automated search-and-replace or migration output as correct without reviewing the resulting behavior.

If an API truly has no direct replacement, investigate the new API, upstream implementation, mappings, NeoForge patches, and dependency source. Then implement an equivalent adapter or migration. Record any unavoidable limitation explicitly and keep the affected feature isolated; do not pretend it is ported.

## 4. Correct migration method

For each incompatible API:

1. Identify the old behavior from the current source, upstream source, call sites, and related tests/resources.
2. Identify the Minecraft 26.2 / NeoForge 26.2 replacement, including changed types, registries, data components, lifecycle, client rendering, and server-side requirements.
3. Port the implementation while preserving inputs, outputs, state transitions, and side effects.
4. Update every caller and related resource definition.
5. Check client/server separation, threading, synchronization, registry timing, and save compatibility.
6. Compile the affected module.
7. Test the behavior in-game or through the closest available automated test.
8. Review the diff for accidental feature deletion and unintended balance changes.

Prefer a small compatibility wrapper when many call sites depend on an old API. Avoid broad mechanical substitutions when the new API has different semantics.

## 5. Feature areas that must be audited

### Registries and content
- Items, block items, blocks, entity types, attributes, professions, POIs, menus, sounds, particles, creative inventory placement, and all DeferredRegister wiring.
- Item definitions, models, blockstates, textures, translations, tags, recipes, loot tables, and villager trades.
- Spawn eggs, their entity data, custom spawn behavior, and inventory/equipment restoration.

### Recruit entities and AI
- Recruitment, ownership, teams, factions, groups, commands, formations, patrols, follow/hold-position behavior, navigation, mounts, inventory, equipment, pickup, food, upkeep, and persistence.
- Target acquisition, melee goals, ranged goals, strategic fire, shield use, weapon selection, and all combat state machines.
- Preserve the original conditions and priorities of goals; do not make behavior simpler just to compile.

### Projectiles and siege compatibility
- Preserve projectile creation, launch direction/velocity, target coordinates, collision/impact handling, damage application, ammunition consumption, reload state, cooldowns, and sounds/visuals.
- Recruits' ballista/catapult code is a compatibility layer for the separate Siege Weapons mod. The actual siege vehicles are supplied by that dependency; do not falsely re-register them as Recruits content or remove the adapter.
- Verify dependency versions and APIs. If an integration is optional, gate it safely by mod presence and preserve its functionality when available. Reflection failures should be diagnosable and should not crash worlds where the optional mod is absent.

### Client, UI, data, and networking
- Screens, widgets, renderers, key mappings, overlays, tooltips, and client events.
- Payload registration, serialization, server/client handlers, permissions, and synchronization.
- SavedData, NBT/data components, UUIDs, registry-aware codecs, world upgrades, and data migration.
- Config values and their defaults.

## 6. Preserve data and gameplay semantics

When migrating saved data:
- retain existing key names and types unless a versioned migration explicitly handles old data;
- use defaults only when the old data is actually absent;
- distinguish absent values from zero/false/empty values where that distinction matters;
- test load-save-load round trips;
- do not change serialization merely to silence a type error.

When migrating combat or AI:
- retain target eligibility, friendly-fire rules, line-of-sight checks, distances, attack intervals, cooldowns, damage sources, equipment predicates, ammo rules, and state transitions;
- use the new platform method with equivalent semantics;
- avoid hard-coded behavior changes unless a separate, documented bug fix is intended.

## 7. Build and CI rules

- Build both modules, not just the first one that compiles.
- Treat every compiler error as a migration task; do not resolve it by deleting the affected feature.
- Read complete CI logs and fix errors in batches by subsystem.
- Re-run the workflow after every meaningful batch and inspect the final commit SHA.
- Check generated resources and the packaged JAR contents.
- Keep commits scoped and descriptive.
- Review automated migration commits. A script can make code compile while changing behavior or persistence semantics.

A green build confirms compilation and packaging only. It does not by itself prove feature parity.

## 8. Required completion checklist

Before declaring the port complete, verify all applicable items:

- [ ] Both mod modules compile and produce their JARs.
- [ ] All original registered items and blocks exist and have working item definitions/models.
- [ ] All original entity types, professions, POIs, spawn eggs, and trades remain registered.
- [ ] Recruit hiring, ownership, inventory, equipment, teams, groups, and commands work.
- [ ] Melee, ranged, shield, armor, mounted, and projectile gameplay remains implemented.
- [ ] Weapon selection, ammunition, reload/charge/fire states, attack timing, damage, and targeting work.
- [ ] Siege-engineer, ballista, and catapult compatibility works when Siege Weapons is installed.
- [ ] Optional integrations do not crash when their dependencies are absent.
- [ ] GUIs, renderers, sounds, particles, networking, and client/server behavior work.
- [ ] Existing saved data loads and can be saved again without losing fields.
- [ ] Resource/data files are present in the final JAR.
- [ ] No feature was removed or disabled solely to get the build passing.
- [ ] Remaining limitations are listed honestly with exact affected features.

## 9. Working instruction for AI assistants

When asked to continue this port, proceed with implementation instead of asking the user to reconfirm ordinary Minecraft gameplay features. Make a feature inventory first, work through the actual source, preserve functionality, commit the changes to the designated port branch, run CI, inspect failures, and report exactly what is and is not complete.

**Default decision:** adapt the code to Minecraft 26.2 / NeoForge 26.2 while preserving the original feature. Do not adapt the feature by deleting it.
