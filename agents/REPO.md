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
- Required: Minecraft, NeoForge (per node: Forge 47.x / Fabric on the other three nodes). DragonMine Z is the target mod: wired on the `1.20.1-forge` node as `modCompileOnly` (`maven.modrinth:dragonminez` pinned to Modrinth version id `GTkzwpju`, 1.20.1-2.2.1 - same pin as `dragonminez-lore` and `dragonminez-lightmans`; change them together) plus `modRuntimeOnly` staging of DMZ and its three mandatory dependencies (geckolib `l8N3pwg6`, curios `IPQlZkz1`, terrablender `IfcgopfA`) for the GameTest run. DMZ exists only for forge 1.20.1, so every DMZ-touching source is gated `//? if forge {`.
- Optional (declared `required: false` in the toml and gated in code): apotheosis (charms, enchanting, equipment-improvement seam), curios (charm slot), Jade (spirit-plant grade overlay), Lightman's Currency (spirit-core sale value).

**Test:** `./gradlew runGameTestServer` - `SmokeGameTests` (`src/gametest/java/org/bitwisemadness/dragonminezcultivation/gametest/SmokeGameTests.java`, active node `1.20.1-forge`; the forge variant smokes mod load, realm ladders, cultivation/progression/XP, network sync, meditation and focus, trickle, feng shui, ley, alchemy and spirit commands, the neoforge variant only mod load). The count's source of truth is the node's build script: `expectedTests` in `build.forge.gradle` (24 at this writing) must equal the `@GameTest` method count in the forge variant of that class, and `build.neoforge.gradle`'s value covers its own variant.

**Gotchas**
- **The active node is `1.20.1-forge`** (`.sc_active_version`) - the pack's loader, and the only node DMZ exists for (Modrinth: forge/1.20.1 only). Every DMZ-touching source carries `//? if forge { ... //?}`; loader-neutral code stays unconditional. Root-alias tasks (`runGameTestServer`, `runClient`) run the active node, and the active node compiles the root `src/` **in place** - so after changing versioned comments or the active version, run `gradlew "Set active project to 1.20.1-forge"` (the chisel) before building; the committed tree stays chiseled to the active node (ignore the template's "reset before commit" advice - it targets the neoforge default).
- **Four-node tree; CI's `./gradlew build` compiles all four nodes** (each node builds through its own `build.<loader>.gradle` per `settings.gradle.kts`). Loader-specific sources must carry stonecutter predicates (`//? if neoforge { ... //?}`); loader-neutral code (pure Java) stays unconditional. A predicate region may contain javadoc - stonecutter escapes the comment delimiters when it chisels.
- **Mod identity lives in one place**: `gradle.properties` - `build.gradle` reads it and the toml/json templates are filled from it at build time. The Java package follows the `AGENTS.md` formula (`dragonminez-cultivation` -> `org.bitwisemadness.dragonminezcultivation`).
- **Cross-repo contract**: `dragonminez-lore` owns power levels - cultivation never writes PL - and lore's config-patch layer must keep loading against this mod's stat rework. Coordinate cross-repo notes before M1's mixin surgery lands.
- **Optional HD resource packs ship inside the jar and list in the Resource Packs menu**: `build.forge.gradle`'s `zipEmbeddedPack-*` tasks zip the folder packs in `resourcepacks/dragonminez_cultivation-64x/` and `resourcepacks/dragonminez_cultivation-128x/` (nearest-neighbor upscales of `assets/dragonminez_cultivation/textures/**`) into `optional_resourcepacks/*.zip` jar entries - a path FML ignores, only `assets/` and `data/` load from a jar - and `client/EmbeddedPackSource` contributes them to the repository behind that menu through Forge's `AddPackFindersEvent`, served by `client/EmbeddedZipPackResources`. OFF by default - players toggle them there like any pack, and nothing is ever copied into their `resourcepacks/` folder. Regenerate the folder packs after any texture change with `powershell -ExecutionPolicy Bypass -File resourcepacks/generate.ps1` and commit the result; the zips are built from those folders at build time, never committed or copied by hand.
- **Datagen ships the datapack**: `./gradlew runData` (forge node) writes `src/generated/resources` from the Java tables (`RealmLadderTables`, `ProgressionTables`); commit the output - CI's drift gate re-runs runData and fails on staleness, and the jar assertion fails when a generated file is missing from any jar (all node scripts include the folder).
- **No mixins exist yet in this repo** (the precision mixin and its wiring live in `dragonminez-overhaul` - decision 10); when M1 lands mixins here, `docs/mixin-rules.md` is binding: client-array mixins load nowhere in CI (gametests run a dedicated server) - never `@Shadow` inherited Minecraft members, and launch `runClient` once before a release.
- **Plan lives in issues**: #1 (master plan - seven owner decisions, absorption audit, milestones M0-M5), #2 (spirit variants). Issues before work; squash-PR to `main`; workflows are template-verbatim (never edited here).
