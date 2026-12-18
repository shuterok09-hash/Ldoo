# Recruits — NeoForge 26.2 port

This module ports **Villager Recruits 1.15.2** to Minecraft 26.2 / NeoForge 26.2.

- Upstream source: https://github.com/talhanation/recruits/tree/1.21.1
- Upstream source commit: `d9df864d927ea1795fa8cb02dcf04aef4188ceb5`
- Original authors: talhanation, messire, kaiserroman
- 26.2 port: Sosiska

The original author, Talhanation, explicitly granted permission for this port. The imported source and assets are kept under `src/main`; the build is isolated from the Living:Settlements module so the output is a separate `recruits-1.15.2+26.2.jar`.

The module uses the 26.2 CoreLib release and the optional 26.2 Corpse API for compatibility compilation.

## AI-assisted porting rules

See the repository-root [AI_PORTING_GUIDE.md](../../AI_PORTING_GUIDE.md) before making migration changes. It defines the full-fidelity requirement: preserve every existing gameplay feature and do not delete, disable, or stub out features just to make the Minecraft 26.2 / NeoForge 26.2 build pass.
