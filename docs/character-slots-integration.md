# Character Slots integration — design doc (canon A117)

Canon A117: "Both overhaul and cultivation need full surface integration
with inmortal's character slots mod." Investigation first, then the
integration shape per mod. Everything below is cited from the shipped jar
(`DBA Micro/mods/DMZCharactersPlus-1.0.0.jar`, CurseForge project 1620993,
file 9304966) decompiled with javap 17 — no public source repo exists
(GitHub search "DMZCharactersPlus": zero repositories).

## 1. What the mod actually is

**Not an equipment-slot system.** "Character slots" = multiple independent
CHARACTERS per Minecraft account: each character carries its own
inventory, TP, skills, transformations, position and advancements
(mods.toml description; the class roster is
snapshot/identification/network, not equipment). The pack runs
`dmzcharacterslots` 1.0.0, author InmortalPx, alongside DMZ 2.2.1,
Sparking 1.5.1 and both our mods.

### Slot model
- `PlayerSlotData` = `{playerId, activeCharacterId, characterIds[]}` —
  the per-account slot table.
- `CharacterProfile` = `{characterId, playerId, name, createdAt,
  lastConnection, playtimeSeconds, locked}` — one row per character.
- Slot COUNT is limited via `config/SlotLimitService` +
  `compat/luckperms/LuckPermsSlotResolver.resolveMaxSlots` (LuckPerms is
  a runtime resolver, not a hard dep in our graph).
- Persistence: `<world>/dmz_character_slots/` with `index.json`
  (global), `players/<uuid>/player.json` (the PlayerSlotData) and
  `players/<uuid>/characters/<charId>/{meta.json, state.nbt.gz,
  backups/}` — atomic writes (`CharacterIndexManager.atomicMove`) and
  automatic backups.

### Snapshot mechanics — the decisive seam
`snapshot/PlayerSnapshotService.capture(player)` is literally
`player.saveWithoutId(tag)` (+ Health normalization); restore is
`player.load(tag)`. Vanilla `saveWithoutId` serializes the **full player
NBT**: inventory (all 41 slots), ender chest, effects, attributes,
`ForgeData` (PersistentData) and **ForgeCaps (every registered
capability)**.

> Consequence: any per-player state that lives in a capability,
> PersistentData, attribute modifier or inventory rides the snapshot
> automatically. Anything in `SavedData` or account-keyed statics does
> not — that is the entire integration problem.

### The switch flow (`snapshot/CharacterSwitchService.switchTo`)
Per-player `ReentrantLock` ("A character switch is already in progress")
→ owner check (`CharacterIndexManager.isOwner`) →
`compat/dragonminez/DmzTransientStateCleaner.clearFor` (fires a SYNTHETIC
`PlayerLoggedOutEvent` into DMZ's own logout handlers: `TickHandler`,
`StrikeAttackHandler`, `EvasionAttackHandler`, `GodRitualService`) →
`snapshot/PlayerResetService.resetForSwitch` (inventory clear) → capture
current → `SnapshotStorage.write` old character state → read new
character state (`state.nbt.gz` with backups fallback) →
`PlayerSnapshotService.restore` → `activeCharacterId` swap →
`DmzPartyStateAdapter`/`PartyManager.leaveParty` →
`restoreExternalState` (DMZ mutant holder + vanilla advancements) →
`compat/dragonminez/DmzClientSyncBridge.forceResync` (sends DMZ's own
`StatsSyncS2C`, `ResourceSyncS2C`, `ProgressionSyncS2C`,
`SkinPixelsSyncS2C` to self+trackers, clears `StatsDeltaSync`, reconciles
health via `DMZ_HEALTH_MODIFIER_UUID` removal + re-apply) →
`display/CharacterDisplayNameHandler.refreshFor(player)` which calls
`player.refreshDisplayName()` + `player.refreshTabListName()` — **both
fire `PlayerEvent.NameFormat` / `TabListNameFormat`**.

Save points: `loadActiveOnLogin` (login), `saveActiveCharacter` (logout +
`ServerStoppingEvent`).

### Storage-mode doctrine (`compat/dragonminez/DmzStorageBridge`)
The author's own rule, stated in log text: DMZ's `NBT` storage type = "no
action needed" (state rides the snapshot); a foreign per-account backend
= "persists progress per account, not per character, and may conflict
with multiple Character Slots" — `takeOverForeignStorage()` shuts DMZ's
foreign backend down (`StorageManager.shutdown()`) when config
`autoTakeOverForeignStorage=true`. Our state holders must satisfy the
same NBT-riding rule.

### API surface and events
- `com.inmopx.dmzcharacterslots.api.CharacterSlotApi.get()` →
  `CharacterSlotService`: `getActiveCharacter(ServerPlayer)` /
  `getActiveCharacter(UUID, MinecraftServer)`, `listCharacters`,
  `createCharacter`, `switchCharacter`, `renameCharacter`,
  `deleteCharacter`.
- `getActiveCharacter` resolves through
  `identification/PlayerSlotManager.loadOrCreate` = a DISK READ
  (`Files.readString` + Gson) under a per-player lock. Calling it per
  tick per player is not viable — event-driven detection only.
- **No custom Forge events are fired anywhere** (constant-pool scan of
  the full jar). The mod's own DMZ integration is hardcoded private
  compat (`captureExternalState`/`restoreExternalState` are private and
  call `compat.dragonminez.*` directly). There is no third-party
  state-capture hook.
- The usable hook the mod itself leaves us: `refreshFor` fires
  `NameFormat`/`TabListNameFormat` at the END of every login-load and
  switch — after restore, resync and everything else. That is our
  detection point.
- Client: SimpleChannel `dmzcharacterslots:main` v1, 9 messages; GUI
  screens (`CharacterSelectionScreen`, `CreateCharacterScreen`,
  `ConfirmDeleteScreen`, `RenameCharacterScreen`) are closed; the
  character preview reads DMZ's own `StatsData`/`Character` record
  (race, level, class, appearance, aura color) via
  `compat/dragonminez/DmzCharacterInfoReader`; player display names are
  rewritten to the active character's name via `NameFormat`/
  `TabListNameFormat`.
- Curios is a declared mandatory dep of the mod but no curios class is
  referenced in its constant pools (declared for the DMZ graph).

### Licence
CurseForge jar `META-INF/mods.toml` = `license="All Rights Reserved"`;
the Modrinth page declares **GPL-3.0-only** (discrepancy flagged to the
owner). No source repo exists, so there is nothing to reference anyway.
Discipline: compile against the shipped jar's API through CurseMaven
(`curse.maven:dragonminezcharactersplus-1620993:9304966`),
never ship it, never copy code — the All-Rights-Reserved reading is the
safe one.

## 2. What "full surface integration" means here

The honest reading of A117 given this architecture: our mods' per-player
state must be **per-character correct** — switching characters switches
our state with zero leaks and zero staleness, and (where the surface
allows) our per-character identity shows through their UI. Three
surfaces exist:

- **S1 — state rides the snapshot.** Capability / PersistentData /
  attribute / inventory state is captured by `saveWithoutId`
  automatically; per holder, verify and document. No code needed, but
  the verification IS part of the integration.
- **S2 — post-switch reaction.** Transient teardown + one forced
  re-sync after a switch, detected event-driven off the `NameFormat`
  the mod fires at the end of every switch (no polling — the API hits
  disk per call, and no switch event exists).
- **S3 — identity-keyed data.** Where a holder is account-keyed BY
  DESIGN and cannot ride (SavedData), key it by the active character id
  when the mod is present.

**Not expressible**: injecting our info into their character-selection
GUI (closed screens, no API; the preview reads DMZ's StatsData only).
Flagged; their roadmap ("support for more addons and mods") is the
upstream path if the owner wants realm/class rows in that GUI.

## 3. Cultivation surfaces (cited)

| Holder | Where it lives | Rides? | Action |
|---|---|---|---|
| `CultivationData` (tiers, progress, focus, research, focusGains, purity AP, pill state, herb grants) | player capability, `ICapabilitySerializable<CompoundTag>` (`data/CultivationData.java:46,622`), clone-safe | YES (ForgeCaps) | S2: forced re-sync after switch — `load()` does not set `dirty` (line 1170+) and `meditationStage` is transient/unserialized, so the client would keep the OLD character's HUD |
| `meditationStage` | transient field on the capability (line 69) | NO (not in `save()`) | S2: reset to -1 on switch (stale stage = wrong aura outline until Sparking's next cycle) |
| Pouches (`PouchItem extends BundleItem`) + `SpatialBackpackItem` contents | inventory item NBT (incl. the SBP wrapper's stack NBT via `SpatialBackpackCapability`) | YES (Inventory) | none — A101 family (capacity pool, bar/slot rules, A101.6 right-click, A101.8 ordering) is item-bound and travels with the character |
| Custom attributes (`CultivationAttributes`: KI_PURITY, BLOOD_PURITY, SPIRIT_REALM, SPIRIT_GRADE) | entity attribute modifiers | YES (serialized modifiers) | none |
| DMZ-cultivation bonus stats (`FocusReconcile` → DMZ `BonusStats`) | DMZ StatsData capability (rides per-character) + our focusGains ledger (rides) | YES (both sides per-character) | S2: re-run `FocusReconcile.reconcile` (idempotent) for exactness |
| `SitGain.GAIN` (per-sit harvest bank) | account-keyed static map (`meditation/SitGain.java:19`) | NO | S2: `SitGain.reset` on switch (the old character's sit bank must not show on the new character's popup) |
| `TrickleTravel.POOL` (travel distance bank) | account-keyed static map (`trickle/TrickleTravel.java:32`) | NO (self-heals: the position restore reads as a >16-block teleport gap) | S2: explicit reset (deterministic > emergent) |
| `FengShuiSite.CACHE` (site score) | account-keyed TTL cache (`fengshui/FengShuiSite.java:56`) | NO (TTL-bounded staleness) | S2: drop the entry (the switch can teleport the body to another site) |
| Client caches (`CultivationScreen`, `MeditationOutlineMixin`, radial) | client copies of the sync packet | — | healed by the S2 forced `CultivationSyncS2C` push (1 tick delayed, after the mod's own `refreshFor` unwinds) |
| Ley/feng-shui world data, alchemy tables | world-level / datapack | n/a | none (not per-player) |
| Sparking meditation sessions | `com.yami.dmzsparking.meditation.Meditation` static state, package-private | NO — and the charslots mod's transient cleaner only clears DMZ classes, not Sparking | **FLAG**: a sit in progress CONTINUES across a switch and its cultivation payouts (our redirect) land on the new character's data. We clear our per-sit state; the sit itself is Sparking's gap — upstream request material (the charslots roadmap names "support for more addons and mods") |
| Display names (HUD, toasts) | rewritten by the mod via `NameFormat`/`TabListNameFormat` | — | automatic — surfaces show the character name |

## 4. Overhaul surfaces (cited)

| Holder | Where it lives | Rides? | Action |
|---|---|---|---|
| `dbcooldowns/CooldownData` (dragon-ball wish cooldowns, playtime clocks) | `SavedData` (world-level), keys `<set>_<uuid>` + profile suffix (`dbcooldowns/CooldownData.java:25,118`) | **NO** | **S3 — the designed seam**: `Identity {AUTO, ACCOUNT, CHARACTER}` + `ProfileSource {ACCOUNT, suffix(identity, player)}` exist precisely for this ("charter issue #36 section 4 — a later step replaces ACCOUNT with a ModList-probed provider; the seam exists so that change never needs a mixin into an absent class"). Wire a `CharacterSlotsProfileSource` (forge-gated, ModList-probed) whose suffix = `"-" + activeCharacterId`; `checkWish`'s existing `IllegalStateException → untimed` path already covers "profile wanted but not ready". Config `personalCooldownScope` default AUTO then resolves per-character. |
| `speed/SpeedLimitState` | `player.getPersistentData()` (`speed/SpeedLimitState.java:36-63`) | YES (ForgeData) | none |
| `init/SpeedAttributes` + movement modifiers | entity attribute modifiers | YES | none |
| `network/DashImpulseS2C` | transient client impulse | — | none |
| mixins into DMZ pipelines (`resources`, `stats`, `speed`, `dbcooldowns` guards) | DMZ state rides (NBT mode) | YES | none |
| class/race identities | DMZ's own StatsData/Character (rides per-character) | YES | none — a character switch already swaps the DMZ identity overhaul reads |

## 5. Implementation inventory

Cultivation — branch `feature/character-slots-integration` off
`origin/main` (alpha.121):
- `build.forge.gradle`: `modCompileOnly` + `modRuntimeOnly`
  `curse.maven:dragonminezcharactersplus-1620993:9304966` (compile
  against the real API; stage it so the GameTest graph exercises the
  real service — the house pattern).
- `mods.toml` template: optional dep block (`mandatory = false`,
  `ordering = "AFTER"`, `versionRange = "[1,)"`).
- New forge-gated `charslots` package:
  - `CharacterSlotsInterop` — ModList guard + `NameFormat` listener +
    seen-character cache (no charslots imports; loads always on forge).
  - `CharacterSlotProbe` — the ONLY class importing
    `com.inmopx.dmzcharacterslots.api` (classloads only behind the
    guard — the A9 optional-dep discipline).
  - `CharacterSwitchReaction` — pure-ours teardown + re-sync, public
    and gametest-callable.
- `TrickleTravel.reset`, `FengShuiSite.drop`,
  `CultivationSyncS2C.push` (extracted from the login hook).
- `CharacterSlotsGameTests` + `expectedTests` 124 → honest count.

Overhaul — branch `feature/character-slots-integration` off its
`origin/main` (alpha.38, `expectedTests` 14 in the build script):
- `dbcooldowns/CharacterSlotsProfileSource` (forge-gated) + ModList-
  probed wiring in the mod constructor's `DbCooldowns.install` path.
- Unit/gametest coverage per the repo's existing seams.

## 6. Flags for the owner

1. **Licence discrepancy** — CurseForge jar says All Rights Reserved,
   Modrinth says GPL-3.0-only, no source published either way. We stay
   on CurseMaven API-only (no code copied) which is clean under both
   readings.
2. **No switch event exists** — detection rides the mod's own
   `NameFormat` refresh. If the author ever adds a real
   character-switched event, the interop should migrate to it (one
   class).
3. **Sparking sessions leak across switches** (not our code; the
   charslots mod's transient cleaner covers DMZ only). Recommend an
   upstream request to InmortalPx; our per-sit state is cleared
   regardless.
4. **Character GUI enrichment is not expressible** (closed screens, the
   preview reads DMZ's StatsData only). Upstream request if wanted.
5. **Slot limits** (config + LuckPerms) are the mod's domain — nothing
   for us to integrate; listed for completeness.
