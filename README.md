# Tinkers' Schema

Tinkers' Schema is a data-driven registration framework for **Tinkers' Construct 2** on Minecraft 1.12.2. It registers custom melee weapons, harvest tools, bows, throwing weapons, ammo and materials from JSON files, so no Java code is involved.

## What It Does

- Every tool the mod registers becomes a full member of the Tinkers' Construct tool system
- A tool is defined by a single JSON file in `config/tinkersschema/tools/`
- The JSON declares the tool's parts, stats, traits, GUI layout and crafting station (Tool Station or Tool Forge)
- Each tool behaves as a first-class Tinkers' item: it is craftable in the Tool Station, repairable, modifiable, and compatible with existing materials
- Materials can also be defined in JSON: existing items and fluids become full Tinkers' material sources, without adding any new content
- Existing Tinkers' Construct content is never modified; the mod only adds new entries

## Recommended Companions

| Mod | Purpose |
|---|---|
| [Resource Loader](https://www.curseforge.com/minecraft/mc-mods/resource-loader) | Optional. Only needed if you keep assets in `.minecraft/resources` instead of the config folder |

## Current Scope

| `tooltype` | Base Class | Use Case |
|---|---|---|
| `sword` | `SwordCore` | Melee weapons |
| `harvest` | `AoeToolCore` | Harvest tools with area-of-effect mining |
| `bow` | `BowCore` | Bows |
| `thrown` | `ProjectileCore` | Throwing weapons that spend their own durability as ammo |
| `ammo` | `ProjectileCore` | Standalone ammo items consumed by launchers; cannot be thrown by hand |

## File Layout

```
.minecraft/
├── config/
│   └── tinkersschema/
│       ├── tools/
│       │   └── <tool_name>.json
│       ├── traits/
│       │   └── <trait_name>.json
│       ├── materials/
│       │   └── <material_name>.json
│       ├── parts/
│       │   └── <part_name>.json
│       └── resources/
│           ├── lang/
│           ├── models/item/tools/
│           ├── models/item/parts/
│           └── textures/items/tools/
└── resources/
    └── tinkersschema/            (Resource Loader, optional)
```

The `resources/` folder is mounted under the `tinkersschema` namespace; the older `resources/assets/<namespace>/` layout still works for any namespace.

## JSON Format

```json
{
  "id": "namespace:tool_name",
  "tooltype": "sword",
  "station": "table",
  "categories": ["WEAPON"],
  "traits": ["splintering"],
  "repairParts": [1, 2],
  "repairModifiers": { "1": 1.5, "2": 1.5 },
  "abilities": {
    "sweep":         { "radius": 1.0, "damageMultiplier": 0.33 },
    "ground":        { "mode": "both", "radius": 1 },
    "harvest":       { "radius": 1 },
    "shear":         {},
    "disableShield": {},
    "offhand":       { "damageMultiplier": 1.0 },
    "charge":        { "effect": "lunge", "chargeTime": 20, "power": 1.0 }
  },
  "parts": [
    { "type": "handle", "item": "tconstruct:tool_rod" },
    { "type": "head",   "item": "tconstruct:bow_limb" },
    { "type": "head",   "item": "tconstruct:bow_limb" }
  ],
  "guiSlots": ["center", "topright", "bottomleft"],
  "stats": {
    "damagePotential": 0.9,
    "attackSpeed": 1.6,
    "knockback": 1.1,
    "bonusAttack": 0.5,
    "attackMultiplier": 1.1,
    "durabilityMultiplier": 1.2,
    "damageCutoff": 15.0,
    "repairModifier": 1.0
  }
}
```

### Key Fields

| Field | Required | Description |
|---|---|---|
| `id` | Yes | Registry name (`namespace:path`) |
| `name` | No | Inline display name; plain string, language map, or `@<lang key>` (defaults to `item.<namespace>.<id>.name`; material prefix is still added) |
| `tooltype` | Yes | `sword`, `harvest`, `bow`, `thrown`, or `ammo` |
| `parts` | Yes | Ordered list of tool parts |
| `station` | No | `table` (default) or `forge` |
| `categories` | No | Any of `TOOL`, `WEAPON`, `HARVEST`, `AOE`, `LAUNCHER`, `PROJECTILE`, `NO_MELEE` |
| `traits` | No | Intrinsic trait IDs |
| `traitColors` | No | Trait name to color map, e.g. `{ "sharp": "red" }` |
| `modifiers` | No | Number of modifier slots at the Tool Forge |
| `repairParts` | No | Part indices that can repair the tool, from `0` |
| `repairModifiers` | No | Per-index repair multiplier, e.g. `{ "1": 1.5 }` |
| `guiSlots` | No | Slot positions (`topleft`, `center`, etc.) or `"x,y"` coordinates |
| `stats` | No | All numeric values default to sensible baselines |
| `effectiveMaterials` | `harvest` | Block materials the tool can mine; without it the tool mines nothing |
| `harvestToolClass` | No | `pickaxe`, `axe`, `shovel`, … |
| `aoeRange` | No | `[width, height, depth]`, defaults to `[1, 1, 1]` |
| `ammo` | No | Ammo items for `bow`; defaults to vanilla arrows plus every `ammo`/`thrown` tool |
| `crosshair` | No | `X`, `INVERSE`, `PLUS`, `T`, `SQUARE` (default) |
| `projectile` | No | Projectile entity for `thrown` and `ammo`: `shuriken` (default), `arrow`, `bolt` |
| `throwSpeed` | No | Launch speed for `thrown`, defaults to `2.1` |
| `cooldown` | No | Ticks between throws for `thrown`, defaults to `4` |
| `durabilityPerAmmo` | No | Durability per shot for `thrown` and `ammo`, defaults to `10` |
| `abilities` | No | Optional abilities: `sweep`, `ground`, `harvest` on every tool type; `charge`, `offhand`, `shear`, `disableShield` on `sword` and `harvest` |

### Abilities

Abilities are opt-in. Adding a block enables it, and a tool without any ability block adds one null check to the hit and block-interaction paths. They are named by what they do, grouped into four categories:

| Category | Abilities | Tools |
|---|---|---|
| Combat | `sweep`, `charge` (`slam`), `offhand`, `disableShield` | see each ability |
| Mobility | `charge` (`lunge`, `boost`) | `sword`, `harvest` |
| Support | `charge` (`potion`) | `sword`, `harvest` |
| Terrain | `ground` | every tool type |
| Gathering | `harvest`, `shear` | `harvest`: every tool; `shear`: `sword`, `harvest` |

**Migration**: the old `till`/`path` blocks are replaced by `ground` with `mode: "till"`, `"path"` or `"both"`; the old `rightClick` block with `type` is replaced by `charge` with `effect`. Both old forms still load for one version and log a warning.

`abilities.sweep` uses the same preconditions as the Tinkers' Construct broadsword: a recovered attack cooldown, grounded, not sprinting, not falling, and enough swing movement. The same target rules apply: the attacker, the main target, and same-team entities are skipped, and entities farther than 3 blocks are ignored. Extra targets receive knockback, the sweep sound, and the player's sweep particles. Traits are not applied to extra targets and each extra target costs no durability, matching the broadsword. A radius of `1.0` matches the broadsword exactly: one block of horizontal reach and a quarter block vertically.

| Field | Default | Description |
|---|---|---|
| `radius` | `1.0` | Horizontal expansion of the main target's bounding box, capped at `8.0`; vertical expansion stays at `0.25` |
| `damageMultiplier` | `0.0` | `0.0` deals a flat 1 point of damage, as the broadsword does; values above `0` deal that fraction of the main hit, capped at `1.0` |

`abilities.ground` works the soil when a block is right-clicked. `mode: "till"` turns soil into farmland, `"path"` turns grass into a grass path, and `"both"` does the two-click chain: grass → grass path → farmland. Conversion delegates to the vanilla iron hoe and iron shovel, so other mods' hoe and shovel hooks still apply, and each conversion uses the Tinkers' Construct durability path with a single cost. `OnMattockHoe` and `OnShovelMakePath` fire on success. Available on every tool type.

| Field | Default | Description |
|---|---|---|
| `mode` | `both` | `till`, `path` or `both`; any other value behaves as `both` |
| `radius` | `1` | Extra blocks converted around the clicked block, capped at `4`; `0` converts only the clicked block |

`abilities.harvest` right-clicks mature crops, reeds and nether wart to collect the drops and replant the seed automatically, like the Tinkers' Construct kama. It works on every tool type, fires the `OnScytheHarvest` event so other mods' hooks still apply, and costs one durability per harvest. Fortune affects the drops.

| Field | Default | Description |
|---|---|---|
| `radius` | `0` | Extra crops harvested around the clicked block, capped at `4`; `0` harvests only the clicked block |

`abilities.charge` holds right-click to charge and releases the effect on let go. It is available on `sword` and `harvest` tools only; `bow`, `thrown` and `ammo` already own their right-click and ignore it. `lunge` dashes forward, `slam` strikes an entity in front with damage scaled by the tool's actual attack, `boost` pushes the player forward while grounded, and `potion` applies the configured potion effects to the user. The `slam` damage goes through the tool's traits, so critical hits, trait damage modifiers and trait hit effects all apply, and it costs one durability. No attack-speed attribute modifiers are used.

| Field | Default | Description |
|---|---|---|
| `effect` | — | `lunge`, `slam`, `boost` or `potion`; any other value leaves the ability off |
| `chargeTime` | `30` | Ticks for a full charge, capped at `72000` |
| `minCharge` | `5` | Ticks needed before the effect fires, capped at `chargeTime` |
| `power` | `1.0` | Effect strength, capped at `10.0` |
| `range` | `3.2` | Reach of the `slam` raytrace, capped at `16.0` |
| `cooldown` | `20` | Item cooldown ticks after release, capped at `600` |
| `potions` | — | For `potion`: potion IDs mapped to `{ duration, amp, target }`, as in custom traits; duration is the full-charge value and scales with charge time, `target` defaults to `player` |

`abilities.offhand` attacks with the tool held in the off-hand when right-clicking, at a three-block reach. Its damage comes from the off-hand tool alone and runs through the full trait chain, independent of the main-hand weapon. The target's hurt resistance and last damage are saved and restored around the hit, so off-hand attacks neither grant nor consume the target's invulnerability ticks. Cooldown is derived from attack speed (`max(5, ceil(20 / speed × cooldownMultiplier))`). It is available on `sword` and `harvest` tools only, and works alongside `charge`: main-hand right-click charges, off-hand right-click attacks.

| Field | Default | Description |
|---|---|---|
| `damageMultiplier` | `1.0` | Multiplier on the off-hand tool's attack, capped at `10.0` |
| `cooldownMultiplier` | `1.0` | Scales the derived cooldown, clamped to `0.25`–`4.0` |

`abilities.shear` right-clicks an `IShearable` entity such as a sheep to collect its drops, using the tool's fortune level and costing one durability. It is available on `sword` and `harvest` tools only.

`abilities.disableShield` lets the tool knock away a player's raised shield, like a vanilla axe. Add an empty block to enable it; it has no fields. It is available on `sword` and `harvest` tools only.

### Custom Traits

Define standalone, non-leveled traits in `config/tinkersschema/traits/*.json`, then reference their `id` in a tool config's `traits` list. One trait per file, or a JSON array of traits in one file. For a single-trait file you can omit `id` and let the file name supply it (`bloodlust.json` → `bloodlust`); entries in an array must each declare `id`. Blocks are grouped by what they do; omit any you don't need.

```json
{
  "id": "bloodlust",
  "stats":      { "attackBonus": 1.0, "durabilityBonus": 100, "modifierSlots": 1 },
  "enchants":   { "minecraft:sharpness": 1 },
  "damage":     { "conditions": { "healthAbove": 0.75, "chance": 0.5 }, "add": { "percent": 0.4 } },
  "knockback":  { "add": { "percent": 0.5 } },
  "mining":     { "conditions": { "onGround": true }, "add": 2.0, "multiply": 1.2 },
  "durability": { "multiply": 0.8 },
  "afterhit":   {
    "conditions": { "critical": true, "targetHealthBelow": 0.3 },
    "potions": { "minecraft:poison": { "duration": 100, "amp": 1 } },
    "heal":    { "amount": 2.0, "target": "player" }
  }
}
```

**Build-time blocks** (`stats`, `enchants`) apply once when the tool is crafted and cost nothing at runtime:

| Block / Field | Default | Description |
|---|---|---|
| `stats.attackBonus` / `miningSpeedBonus` | `0` | Added to the tool's attack / mining speed stat |
| `stats.attackSpeedMultiplier` | `1.0` | Multiplies the tool's attack speed stat |
| `stats.durabilityBonus` / `modifierSlots` | `0` | Added durability / modifier slots |
| `enchants` | — | Map of enchantment IDs to levels; level clamped to the enchantment's max |

**Runtime blocks** (`damage`, `knockback`, `mining`, `durability`, `afterhit`) all share a `conditions` block. Every listed condition (including `chance`) must pass.

| Field | Default | Description |
|---|---|---|
| `conditions` | — | Conditions and trigger probability; see below |

Numeric blocks (`damage`, `knockback`, `mining`, `durability`) use one formula:

```
result = (current + flat + base × add.percent) × multiply
```

`add` is either a number (`flat`) or `{ "flat": ..., "percent": ... }`. `base` is the tool's panel value: `damage` for `damage`/`durability`, `knock` for `knockback`, `originalSpeed` for `mining`. So `"add": { "percent": 0.4 }` adds 40% of the panel value without discarding other traits' contributions, while `"multiply": 1.4` multiplies the current value including other traits' contributions. (`base` is still accepted as an alias for `percent`.)

`damage` and `knockback` accept an optional `scaling` that multiplies only the `add.percent` term by a health ratio: `targetHealth`, `targetMissingHealth`, `ownHealth` or `ownMissingHealth` (`1` minus the ratio, `own` is the attacker, `target` the victim). Values are case-insensitive and ignore spaces, so `"target missing health"` works too. The ratio is clamped to `0`–`1` and becomes `0` when the entity is missing or has no max health, so `"scaling": "targetMissingHealth", "add": { "percent": 0.6 }` adds nothing at full health and up to 60% panel damage as the victim's health drops. `mining` and `durability` ignore `scaling`, and a missing `add.percent` disables scaling entirely.

| Condition | Description |
|---|---|
| `chance` | Trigger probability `0`–`1` (default `1.0`) |
| `healthBelow` / `healthAbove` | Attacker's current health is strictly below / above this fraction of max health (`0`–`1`, e.g. `0.6` = 60%); listing both requires the ratio to fall between them |
| `targetHealthBelow` / `targetHealthAbove` | Same check on the victim's current health |
| `critical` | Whether the hit is critical |
| `sprinting` / `onGround` / `inWater` / `sneaking` / `burning` / `wet` / `daytime` / `raining` / `undead` / `immuneToFire` / `hungry` / `offhandEmpty` | Attacker state; `hungry` and `offhandEmpty` require a player |
| `targetOnGround` / `targetWet` / `targetUndead` / `targetImmuneToFire` / `targetAlive` | Victim state; `targetAlive: false` limits `afterhit` to killing blows |
| `potion` | Potion ID, or `{ id, amp, max, on }`; `on` defaults to `target`, `amp` to `0` (any level) |

Any boolean condition can be negated with `false`, e.g. `"undead": false` or `"hungry": false`.

`afterhit` runs only on the server and only when damage was actually dealt (`dealt > 0`). By default the victim must survive; set `conditions.targetAlive: false` to fire only on killing blows. `target` is `"player"` (the attacker) or `"target"` (the victim, default):

| Field | Description |
|---|---|
| `potions` | Map of potion IDs to `{ duration, amp, target }`; duration in ticks, `amp` defaults to `0` (`amplifier` still accepted) |
| `fire` | Seconds to set the victim on fire (`0`–`3600`); only living, non-fire-immune targets, with fire protection reducing the duration |
| `heal` | Healing amount (number or `{ amount, target }`); defaults to `player` |
| `healthDelta` / `healthPercentDelta` | Flat health change, or a fraction of max health (`0.2` = 20%), defaulting to `target`; negative values deal health loss (`healthPercent` still accepted for `healthPercentDelta`). Health loss never kills: a value that would drop health to `0` leaves `1` health instead, so finishes should use a `damage` block |

Names and descriptions can live right in the trait JSON, so one file is enough. `name` and `desc` accept either a plain string for all languages or a map of language codes; `\\n` becomes a line break. Tool JSONs accept an optional `name` and `desc` in the same format — for long tool descriptions, keep the text in a lang file and reference it with `"@item.<namespace>.<id>.desc"`, or write it inline with `\\n` breaks:

```json
"name": { "en_us": "Bloodlust", "zh_cn": "嗜血" },
"desc": "§oEmpowered above 75% health.§r"
```

A string starting with `@` is treated as a language key reference, resolved at display time (e.g. `"@item.tconstruct.broadsword.name"`). Text is parsed once when the config loads and looked up by the current language code, so switching language or reloading resources takes effect immediately. Missing languages fall back to `en_us`, then to any listed language. Omitting `name` or `desc` uses the standard Tinkers' Construct lang keys as before, so `lang/en_us.lang`, `lang/zh_cn.lang` and resource packs still work; inline text takes precedence over the matching lang key:

```
modifier.bloodlust.name=Bloodlust
modifier.bloodlust.desc=Empowered above 75% health.
item.tinkersschema.my_tool.name=My Tool
```

### Custom Materials

Register Tinkers' Construct materials from JSON in `config/tinkersschema/materials/*.json`. A material binds items and a fluid — either an existing fluid or one created inline for that material — so any item or molten fluid can become a full material source for part crafting, smelting and casting. One material per file with the file name supplying the id (`blazewood.json` → `blazewood`), or a JSON array where each entry declares `id`.

```json
{
  "name": { "en_us": "Blazewood", "zh_cn": "炽木" },
  "color": "#96542e",
  "items": {
    "ingot":  "blaze",
    "nugget": "blaze",
    "block":  "blaze"
  },
  "fluid": "tconstruct:molten_glass",
  "stats": {
    "head":      { "durability": 480, "miningspeed": 6.5, "attack": 4.0, "harvestlevel": 2 },
    "handle":    { "modifier": 1.2, "durability": 40 },
    "extra":     { "durability": 120 },
    "bow":       { "drawspeed": 28, "range": 1.1, "bonusdamage": 1 },
    "bowstring": { "multiplier": 1.1 },
    "shaft":     { "multiplier": 0.85, "bonusammo": 12 },
    "fletching": { "accuracy": 0.85, "multiplier": 1.2 }
  },
  "traits": ["infuriation"]
}
```

| Field | Required | Description |
|---|---|---|
| `id` | Array only | Material identifier; for a single material omitted, the file name (without `.json`) supplies it; lowercase letters, digits and underscores only |
| `name` | No | Inline display name, same format as tool names; defaults to the `material.<id>.name` lang key |
| `color` | No | Hex `#96542e` / `0x96542E`, or a named color like `gold`; defaults to white |
| `items` | No | Form keys mapped to an item source or an array of sources, see below |
| `fluid` | No | A fluid id string to reference an existing fluid, or an object to create a fluid for this material; makes the material castable and registers part casting and item melting |
| `craftable` | No | Overrides the automatic part-builder decision: `false` keeps items as melting sources but closes the part builder, `true` opens it even without items; omitted, items decide |
| `smeltery` | No | Set `false` to skip all melting and casting recipe registration for this material — no item melting or cast-back, no tool part melting or casting, not castable; the part builder route and a configured inline fluid are unaffected. Omitted, everything registers |
| `base` | No | Integer scaling the standard item form amounts with the ingot as the baseline (`144`): every form scales by the same factor — `288` doubles all material amounts (`nugget` base/9, `block` ×9, `shard` /2, `fragment` /4, `gem` ×4.625); omitted, the standard amounts apply unchanged; fractional results round down for melting and up for casting and part building; applies to part-builder crafting, full item ID melting and the full-item-ID cast-back cycle. Ore dictionary suffix sources keep Tinkers' standard smelting amounts in the smeltery |
| `stats` | No | Stat blocks; each block requires all of its fields, an incomplete block is skipped with a warning |
| `traits` | No | Trait identifiers applied as default traits — a flat array binds to every part, an object maps the special key `all` (universal, same as the array form) or a part name (`head`, `handle`, `extra`, `bow`, `bowstring`, `shaft`, `fletching`, `core`, `plates`, `trim`) to trait ids; as in Tinkers' Construct itself, part-specific traits replace universal traits on that part; resolved after all mods load |
| `looks` | No | Optional client-side renderer block (see below); omitted keeps the standard color tint |

A single-material file may omit `id`, in which case the file name (without `.json`) becomes the material id; array entries must declare `id`. Identifiers accept lowercase letters, digits and underscores only (`[a-z0-9_]+`) and are not auto-rewritten, so an invalid file name is skipped with a warning.

Item sources follow Tinkers' Construct's own value system. The keys are material forms — `ingot` (144), `nugget` (16), `block` (1296), `shard` (72), `fragment` (36), `gem` (666) — and each value is either a single source or an array of sources. A source is an ore dictionary suffix (`blaze` → `ingotBlaze`, `nuggetBlaze`, …), a full item ID (`minecraft:blaze_rod`), or a full item ID with metadata (`biomesoplenty:gem:1`, metadata `0`–`32767`). The first `ingot` source doubles as the representative item shown in GUIs. Items give the material part-builder crafting at the form's value; with a fluid, suffix items are melted and castable through the standard ore cycle, and full item IDs are melted into the fluid for their value in millibuckets. Full item IDs in `nugget` and `ingot` forms are also castable back from the fluid on the casting table with Tinkers' nugget and ingot casts (16 / 144), and `block` forms are castable in the casting basin without a cast (1296) — mirroring Tinkers' own metal cycle; all other forms melt only.

A material with `items` and no `fluid` is craftable (part builder); a material with a `fluid` is castable (casting table); with both, both routes work. The optional `craftable` flag overrides this: `false` keeps items as melting sources and the representative item while closing the part builder (a castable-only material), and `true` opens it even without items. Without `stats` the material registers with a warning, since no tool part can use a statless material. `handle.durability` and `extra.durability` may be negative to reduce total tool durability; `head.durability`, `harvestlevel` and `shaft.bonusammo` are clamped to non-negative values.

With Construct's Armory (ConArm) installed, `stats.armor` adds armor stats for the material: `core` (`durability`, `defense`), `plates` (`modifier`, `durability`, `toughness`) and `trim` (`durability`), registered through ConArm's public API so its Armor Station and armor recipes accept the material like any built-in one. The three blocks are independent; each requires all of its fields. Without ConArm the block is ignored with a warning, and everything else works as usual.

Names use the standard Tinkers' lang keys — `material.<id>.name` for the display name and `material.<id>.prefix` for the tool-name prefix; without a prefix key, tools read `<Material Name> <Tool Name>`.

`looks` selects one of Tinkers' Construct's material renderers for the material's parts and book pages, applied on the client at startup; the server never loads or applies renderer classes. Its short form mirrors Pewter's `looks` and uses the material `color`:

```json
"looks": { "shininess": 0.25, "brightness": 0.25, "hueshift": -0.1 }
```

| Field | Required | Description |
|---|---|---|
| `type` | No | `metal` (default), `metal_textured`, `multicolor`, `inverse_multicolor`, `block`; `colored` / `default` keep the standard tint |
| `shininess` | No | Metal shininess, alias `shinyness`; defaults to `0` |
| `brightness` / `hueshift` | No | Metal brightness and hue shift; default to `0` |
| `texture` | Types `metal_textured` and `block` | Resource path such as `minecraft:blocks/netherrack`; the texture itself is player-managed |
| `dark` / `mid` / `bright` | Types `multicolor` and `inverse_multicolor` | Color strings in the same format as `color` |
| `suffix` | No | Part texture variant suffix, alias `variant`, lowercase letters, digits and underscores only; uses Tinkers' `_<suffix>` part textures such as `contrast` (flint/obsidian) or `bone_base` (bone) |

For example, `"looks": { "type": "colored", "suffix": "contrast" }` gives the flint-style high-contrast part texture, and `"looks": { "type": "colored", "suffix": "bone_base" }` gives the bone-style part texture. The suffix works with every renderer type and is applied through Tinkers' public `MaterialRenderInfo.setTextureSuffix`; a missing variant texture falls back to the standard part texture. Tinkers' own resource reload resets material render info, so a client reload listener re-applies `looks` (only installed when at least one material uses `looks`).

A missing required field or unknown `type` logs a warning and leaves the default color tint in place.

#### Inline Fluid

Set `fluid` to an object to create a dedicated molten fluid for this material; the fluid id is the material id. `{}` is enough for the typical case: it inherits the material's `color`, derives its display name from the material's inline `name` with a per-language template (`Iron` → `Molten Iron`, `铁` → `熔融铁`), defaults to vanilla lava's physical properties, and registers a placeable `tinkersschema:molten_<id>` block and universal bucket support. An id already registered by another mod is skipped with a warning.

```json
{
  "name": { "en_us": "Sterling Silver", "zh_cn": "纯银" },
  "color": "#D6D6E2",
  "items": { "ingot": "mod:sterling_silver_ingot" },
  "fluid": { "temperature": 900, "luminosity": 4, "rarity": "rare" }
}
```

| Field | Required | Description |
|---|---|---|
| `name` | No | Inline display name for the fluid and its block; when the material has an inline `name`, defaults to the derived name from `prefix` (see below), otherwise `fluid.tinkersschema.<id>.name` |
| `prefix` | No | Display-name template applied to the material's inline `name`; `%s` is the placeholder. Either a single template for all languages (`"Molten %s"`) or a language map (`{"en_us": "Molten %s", "zh_cn": "熔融%s"}`); languages without an entry fall back to the defaults below. Omitting `prefix` uses the defaults directly |
| `color` | No | Hex `#D6D6E2` / `0xD6D6E2`, or a named color like `gold`; defaults to the material's `color` |
| `type` | No | `molten` (default, metal texture), `liquid` (liquid texture) or `stone` (stone texture); chooses the Tinkers' fluid texture family and block material. The derived-name defaults follow `type`: `molten` and `stone` use `Molten %s` / `熔融%s`, `liquid` uses the bare material name |
| `temperature` | No | Fluid temperature in Kelvin, default `1300` (vanilla lava); clamped to `0`–`100000` |
| `luminosity` | No | Light level `0`–`15`, default `15` (vanilla lava) |
| `density` | No | Density, default `3000` (vanilla lava); negative values make lighter-than-air fluids |
| `viscosity` | No | Viscosity, default `6000` (vanilla lava); clamped to `200`–`1000000` to keep fluid block tick intervals sane |
| `gaseous` | No | Whether the fluid is gaseous, default `false` |
| `rarity` | No | Item rarity name: `common` (default), `uncommon`, `rare` or `epic` |
| `block` | No | Default `true`: registers a placeable `tinkersschema:molten_<id>` block; `false` keeps the fluid in tanks and the smeltery without a world block |
| `bucket` | No | Default `true`: allows filling Forge's universal bucket (enabled by Tinkers' Construct); `false` disables it |

Fluid blocks are rendered with Forge's own fluid model and Tinkers' Construct's own grayscale fluid textures (MIT, referenced at runtime, never bundled), tinted with the configured color. With no inline fluid configured, no fluid class is loaded and no event listener is attached.

### Custom Parts

Register Tinkers' Construct tool parts from JSON in `config/tinkersschema/parts/*.json`. A part defines only its identity — `cost` and an optional inline display name — and its "type" (head, handle, bow limb, …) emerges from the tool JSONs that reference it, exactly like built-in parts. One part per file with the file name supplying the id, or a JSON array where each entry declares `id`.

```json
{
  "name": { "en_us": "Cheap Handle", "zh_cn": "廉价手柄" },
  "cost": "0.5 ingot"
}
```

| Field | Required | Description |
|---|---|---|
| `id` | Array only | Part identifier; defaults to the file name; lowercase letters, digits, `_`, `.` and `-` |
| `name` | No | Inline display name, same format as tool names; the material name is prefixed automatically (`Iron Cheap Handle`); defaults to the `item.tinkersschema.<id>.name` lang key |
| `cost` | Yes | Material value consumed per part; a raw number or a "count + unit" string; also the fluid amount in millibuckets when casting the part (clamped to 65536) |

`cost` units: `nugget` 16 (1/9 ingot), `fragment` 36 (1/4), `shard` 72 (1/2), `ingot` 144, `gem` 666, `block` 1296. The count is optional and may be a decimal (`"0.5 ingot"` = 72, `"ingot"` = 144); the result must be exactly an integer or the part is skipped with a warning. Chinese aliases (粒/碎屑/碎片/锭/宝石/块) work the same way.

Reference the part in a tool JSON as `"tinkersschema:<id>"` in the `parts` list. A part referenced by at least one registered tool receives its stencil automatically; parts referenced by no tool get none. Melting and casting recipes cover every material without extra configuration, because the recipes are generated after all mods register their parts.

All resources are player-managed: place the part model at `models/item/parts/<id>.tmat.json` (and its texture) in the config resources folder. A missing model is reported and skipped; the part still works, it just renders without a model.

## Assets

Paths below are relative to a namespace root. The client mounts `config/tinkersschema/resources/` directly under the `tinkersschema` namespace, so files go in `config/tinkersschema/resources/models/...`, `config/tinkersschema/resources/lang/...`, and so on. The older `config/tinkersschema/resources/assets/<namespace>/` layout still works (and is needed for custom namespaces), as do normal resource packs and Resource Loader's `resources/<namespace>/` layout. A tool whose `id` specifies another namespace, such as `mymod:pickaxe_axe`, reads from `assets/mymod/` or a resource pack.

The folder is mounted when the game starts, and it is optional: without it the mod asks for nothing and the assets come from packs as before. Add it before launching, or restart after you create it.

| Path | Purpose |
|---|---|
| `models/item/tools/<tool_name>.tcon.json` | Layered tool model |
| `models/item/tools/<tool_name>.mod.json` | Modifier overlay map (optional) |
| `models/item/parts/<part_id>.tmat.json` | Part item model |
| `textures/items/tools/<tool_name>/<layer>.png` | Grayscale layer textures (16×16) |
| `lang/<locale>.lang` | Tool, part and material names |

Textures are grayscale; Tinkers' Construct applies material colors at render time.

### Modifier Overlays

Tinkers' Construct indexes its own modifier textures by tool name, and those tables only list the built-in tools, so a custom tool name never matches them. A `.mod.json` beside the tool model supplies the mapping for that tool — for `tinkersschema:pickaxe_axe` that is `resources/models/item/tools/pickaxe_axe.mod.json` (or `assets/tinkersschema/models/item/tools/pickaxe_axe.mod.json` in a pack):

```json
{
  "textures": {
    "sharpness": "tconstruct:items/pickaxe/mod_sharpness",
    "diamond": "tconstruct:items/pickaxe/mod_diamond"
  }
}
```

Keys are modifier identifiers; values are the overlay textures drawn on top of the tool model, so reuse the textures of the vanilla tool the model is based on to keep the UV layout aligned. Modifiers absent from the map render without an overlay, and the file is only read while the tool model bakes.

## Roadmap

- Armor is not planned: Tinkers' Construct has no armor system on 1.12.2

## License

MIT (mod code). ForgeDevEnv template by CleanroomMC retains its own MIT license. Custom fluids do not bundle any upstream assets: they reference Tinkers' Construct's grayscale fluid textures (MIT, by SlimeKnights) at runtime through its public API.