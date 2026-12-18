# Repository instructions for coding agents

This repository contains two Minecraft mods: **Villager Recruits** and **Living:Settlements**. The target for this port is **Minecraft 26.2 + NeoForge 26.2**.

## Read before editing

1. Read [AI_PORTING_GUIDE.md](AI_PORTING_GUIDE.md) for the full-fidelity migration rules.
2. When editing the Recruits module, also read [recruits/PORTING.md](recruits/PORTING.md).
3. Check [AI_PORTING_STATUS.md](AI_PORTING_STATUS.md) before choosing the next task, and update it when an audit or migration milestone changes.

## Project context

Combat, weapons, projectiles, damage, shields, mounted combat, siege controllers, and targeting in this repository are **Minecraft gameplay systems** implemented with Minecraft entities, items, attributes, AI goals, and NeoForge APIs. Interpret those names in this game-code context.

The task is to port and preserve the existing mod behavior. Do not remove, disable, stub, or silently simplify a gameplay feature just to make compilation pass. In particular, preserve the original AI goals, equipment selection, target eligibility, friendly-fire rules, attack timing, ammunition handling, projectile behavior, and optional integrations.

## Migration workflow

For each change:

- Inspect the existing implementation, its callers, and the corresponding upstream behavior.
- Confirm the Minecraft 26.2 / NeoForge 26.2 API replacement rather than guessing from a method name.
- Preserve gameplay semantics and saved data. Avoid unrelated balance changes.
- Prefer small, reviewable changes. Do not apply broad search-and-replace migrations without inspecting the resulting code.
- Keep optional integrations optional, but functional when their dependency is installed.
- Distinguish compile-time verification from in-game verification. Never claim gameplay is tested unless it has actually been run in-game.

## Build checks

The CI workflow compiles and packages both modules. The equivalent Gradle commands are:

```bash
gradle --no-daemon compileJava :recruits:compileJava
gradle --no-daemon build :recruits:build
```

A successful build is necessary but does not prove AI, combat, rendering, networking, or save compatibility. Record untested behavior honestly in `AI_PORTING_STATUS.md`.
