# Porting status and manual audit

Last updated: 2026-12-18  
Target branch: `port/26.2-neoforge`  
Target platform: Minecraft 26.2 / NeoForge 26.2

## Verified build status

GitHub Actions run [#175](https://github.com/shuterok09-hash/Ldoo/actions/runs/50310075972), event commit `8ef6092288d76b93cade2ccadc12b7ad13e47707`, completed successfully on 2026-12-18.

The run completed all relevant steps:
- `Migrate legacy Forge APIs`
- `Compile Living:Settlements and Recruits`
- `Build both mod jars`
- `Upload mod artifacts`

This run includes the `RecruitFollowOwnerGoal` constructor-distance correction described below. It verifies compilation and packaging, not in-game behavior. A later successful build should be recorded here after further source changes.

The workflow's migration step can commit and push source changes. A concurrency group has now been added to serialize 26.2 workflow runs and prevent parallel migration jobs from racing to push to the same branch.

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

## Next verification tasks

1. Launch a 26.2 client and dedicated server with Recruits installed.
2. Test follow-owner, hold-position, move-to-position, patrol and formation movement, including doors, water, obstacles and mounts.
3. Test target acquisition, melee, bow, crossbow, musket integration (when installed), shield behavior and horseman behavior.
4. Test strategic fire and siege controllers with and without their optional dependency.
5. Test client/server synchronization and save/reload of recruit state, equipment, targets, groups and commands.
6. Re-run both Gradle build tasks after every source migration batch and record the result here.

## Reporting rule

Keep three states separate: **present in source**, **compiles**, and **tested in-game**. Do not mark an AI or combat feature complete based only on its class existing or the JAR building.
