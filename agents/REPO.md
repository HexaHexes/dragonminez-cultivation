# Repo rules - dragonminez-cultivation

Repo-specific rules and notes. The org-wide `AGENTS.md` beside this file is
maintuted in [`neoforge-mod-template`](https://github.com/HexaHexes/neoforge-mod-template)
and pulled in verbatim - **never hand-edit it.** Everything in this file is this
repo's own and is edited freely; keep it aligned with the org rules rather than
restating them.

**Repo:** `HexaHexes/dragonminez-cultivation` - **Mod ID:** `dragonminez_cultivation` - **Branch:** `main` (the one-tree rule)
**Platform:** four-node Stonecutter tree - `1.20.1-forge` (the pack line, Forge 47.4.18), `1.20.1-fabric`, `1.21.1-neoforge` (21.1.259), `1.21.1-fabric` - **Jar:** `build/libs/dragonminez_cultivation-<loader_id>-<minecraft_version>-<version>.jar`

Xianxia/Wuxia cultivation addon for DragonMine Z: players grow three dantian
realm tracks (physical / energy / spiritual) through meditation and world
trickle, cultivation gates DMZ content and writes player attributes directly
(heavy mixin campaign - the master plan is issue #1), and spirit variants
(beasts, herbs) feed the alchemy ladder (issue #2).

**Dependencies**
- Required: Minecraft, NeoForge (per node: Forge 47.x / Fabric on the other three nodes). DragonMine Z is the target mod: its `modCompileOnly` wiring and the mandatory toml dependency entries ship with M1's first DMZ-touching code, pinned to Modrinth version id `GTkzwpju` (1.20.1-2.2.1) - same pin as `dragonminez-lore` and `dragonminez-lightmans`; change them together.
- Optional (declared `required: false` in the toml and gated in code): apotheosis (charms, enchanting, equipment-improvement seam), curios (charm slot), Jade (spirit-plant grade overlay), Lightman's Currency (spirit-core sale value).

**Test:** `./gradlew runGameTestServer` - `SmokeGameTests` (1 smoke test: this mod loads and the empty structure template resolves). `expectedTests = 1`
in `build.gradle` must match the `@GameTest` count.

**Gotchas**
- **Four-node tree; CI's `./gradlew build` compiles all four nodes** (root `build.gradle` is inert - each node uses only its own buildscript). Loader-specific sources must carry stonecutter predicates (`//? if neoforge { ... //?}`); loader-neutral code (pure Java) stays unconditional. A predicate region may contain javadoc - stonecutter escapes the comment delimiters when it chisels.
- **Mod identity lives in one place**: `gradle.properties` - `build.gradle` reads it and the toml/json templates are filled from it at build time. The Java package follows the `AGENTS.md` formula (`dragonminez-cultivation` -> `org.bitwisemadness.dragonminezcultivation`).
- **Cross-repo contract**: `dragonminez-lore` owns power levels - cultivation never writes PL - and lore's config-patch layer must keep loading against this mod's stat rework. Coordinate cross-repo notes before M1's mixin surgery lands.
- **No mixins exist yet**; when M1 lands them, `docs/mixin-rules.md` is binding: client-array mixins load nowhere in CI (gametests run a dedicated server) - never `@Shadow` inherited Minecraft members, and launch `runClient` once before a release.
- **Plan lives in issues**: #1 (master plan - seven owner decisions, absorption audit, milestones M0-M5), #2 (spirit variants). Issues before work; squash-PR to `main`; workflows are template-verbatim (never edited here).
