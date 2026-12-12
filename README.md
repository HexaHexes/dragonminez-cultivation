# DragonMine Z: Cultivation

A Xianxia/Wuxia cultivation layer for DragonMine Z: grow three dantian realm
tracks - physical, energy and spiritual - through meditation, world trickle
and tribulation breakthroughs, and let your cultivation gate everything DragonMine
Z has to offer. The stronger your realms, the further you sense, the harder you
hit, and the more of DMZ's techniques, forms and places open to you.

## What it does

- **Three realm ladders** (lower/middle/upper dantian): a physical track for
  body and vitality, an energy track for ki, and a spiritual track that opens
  alchemy research - each with its own breakthroughs, and heavenly tribulations
  waiting at the top tiers.
- **Meditation**: sit anywhere to cultivate, with a focus selector that directs
  each session at a realm, a single aspect or a whole track - and feng shui
  site scoring that rewards meditating in the right place, with the area's own
  energy (amount and purity) shaping every gain.
- **Cultivation gates DMZ content**: techniques, forms and high-end areas
  require realm tiers, and growth comes from cultivation alone - no TP
  purchases, no shortcuts.
- **Direct stat growth**: breakthroughs write player attributes directly, in
  decimals, with no upper bound - improvement never stops, it just gets harder.
- **Spirit variants**: animals sometimes spawn as ancient beasts and plants as
  spirit herbs, aura-lit and growing stronger with age and predation, dropping
  spirit cores and harvests that feed alchemy.

Development runs from the plan in this repository's issues; nothing above has
shipped yet - see **Status** below.

## Status

Early development. The scaffold builds and tests green; the realm data model,
meditation, gating, alchemy and tribulations land milestone by milestone
([issue #1](https://github.com/HexaHexes/dragonminez-cultivation/issues/1) is
the master plan, [issue #2](https://github.com/HexaHexes/dragonminez-cultivation/issues/2)
covers spirit variants).

## Dependencies

| | Mod | Why |
|---|---|---|
| Required | Minecraft | — |
| Required | NeoForge | — |
| Required | DragonMine Z | The mod this addon extends; declared when the first DMZ-touching code lands |
| Optional | Apotheosis | Charms, enchanting and equipment-improvement seam for spirit research |
| Optional | Curios | Charm slot |
| Optional | Jade | Shows a spirit plant's grade and class on the block overlay |

## In-game config editing

Mods built with this template can be edited in-game with
[Configured](https://www.curseforge.com/minecraft/mc-mods/configured) - install
it like any other mod; it adds no code to this one. Open the mod list, select a
mod, press Config, and change values directly: Configured writes through
NeoForge's config system, so a reload applies the new values without restarting
the game.

## Credits

- Built on [NeoForge](https://neoforged.net/).

## License

GNU Lesser General Public License v2.1 — see [`LICENSE`](LICENSE).
Copyright (c) 2026 Bitwise Madness.

## AI disclosure

Parts of this project were written with the assistance of AI coding tools.
AI-assisted code, data and documentation ship only after human review by the
maintainers.
