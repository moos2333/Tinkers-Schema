# Tinkers' Schema

Tinkers' Schema is a data-driven tool registration framework for **Tinkers' Construct 2** on Minecraft 1.12.2. It registers custom melee weapons, harvest tools, bows, throwing weapons and ammo from JSON files, so no Java code is involved.

## What It Does

- Every tool the mod registers becomes a full member of the Tinkers' Construct tool system
- A tool is defined by a single JSON file in `config/tinkersschema/tools/`
- The JSON declares the tool's parts, stats, traits, GUI layout and crafting station (Tool Station or Tool Forge)
- Each tool behaves as a first-class Tinkers' item: it is craftable in the Tool Station, repairable, modifiable, and compatible with existing materials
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
│       └── resources/
│           └── assets/
│               └── tinkersschema/
│                   ├── lang/
│                   ├── models/item/tools/
│                   └── textures/items/tools/
└── resources/
    └── tinkersschema/            (Resource Loader, optional)
```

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
    "sweep": { "radius": 1.0, "damageMultiplier": 0.33 },
    "till": { "radius": 1 },
    "path": { "radius": 1 },
    "rightClick": { "type": "lunge", "chargeTime": 20, "power": 1.0 }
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
| `tooltype` | Yes | `sword`, `harvest`, `bow`, `thrown`, or `ammo` |
| `parts` | Yes | Ordered list of tool parts |
| `station` | No | `table` (default) or `forge` |
| `categories` | No | Any of `TOOL`, `WEAPON`, `HARVEST`, `AOE`, `LAUNCHER`, `PROJECTILE`, `NO_MELEE` |
| `traits` | No | Intrinsic trait IDs |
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
| `abilities` | No | Optional abilities: `sweep`, `till`, `path` on every tool type; `rightClick` and `shear` on `sword` and `harvest` |

### Abilities

Abilities are opt-in. Adding a block enables it, and a tool without any ability block adds one null check to the hit and block-interaction paths. All three abilities work on every tool type.

`abilities.sweep` uses the same preconditions as the Tinkers' Construct broadsword: a recovered attack cooldown, grounded, not sprinting, not falling, and enough swing movement. The same target rules apply: the attacker, the main target, and same-team entities are skipped, and entities farther than 3 blocks are ignored. Extra targets receive knockback, the sweep sound, and the player's sweep particles. Traits are not applied to extra targets and each extra target costs no durability, matching the broadsword. A radius of `1.0` matches the broadsword exactly: one block of horizontal reach and a quarter block vertically.

| Field | Default | Description |
|---|---|---|
| `radius` | `1.0` | Horizontal expansion of the main target's bounding box, capped at `8.0`; vertical expansion stays at `0.25` |
| `damageMultiplier` | `0.0` | `0.0` deals a flat 1 point of damage, as the broadsword does; values above `0` deal that fraction of the main hit, capped at `1.0` |

`abilities.till` turns soil into farmland and `abilities.path` turns grass into a grass path when a block is right-clicked. Both delegate the block conversion to the vanilla iron hoe and iron shovel, so other mods' hoe and shovel hooks still apply, and both use the Tinkers' Construct durability path with a single durability cost per use. Tinkers' Construct's own `OnMattockHoe` and `OnShovelMakePath` events fire on success.

| Field | Default | Description |
|---|---|---|
| `radius` | `1` | Extra blocks converted around the clicked block, capped at `4`; `0` converts only the clicked block |

`abilities.rightClick` holds right-click to charge and releases the effect on let go. It is available on `sword` and `harvest` tools only; `bow`, `thrown` and `ammo` already own their right-click and ignore it. `lunge` dashes forward, `slam` strikes an entity in front with damage scaled by the tool's actual attack, and `boost` pushes the player forward while grounded. The `slam` damage goes through the tool's traits, so critical hits, trait damage modifiers and trait hit effects all apply, and it costs one durability. No attack-speed attribute modifiers are used.

| Field | Default | Description |
|---|---|---|
| `type` | — | `lunge`, `slam` or `boost`; any other value leaves the ability off |
| `chargeTime` | `30` | Ticks for a full charge, capped at `72000` |
| `minCharge` | `5` | Ticks needed before the effect fires, capped at `chargeTime` |
| `power` | `1.0` | Effect strength, capped at `10.0` |
| `range` | `3.2` | Reach of the `slam` raytrace, capped at `16.0` |
| `cooldown` | `20` | Item cooldown ticks after release, capped at `600` |

`abilities.shear` right-clicks an `IShearable` entity such as a sheep to collect its drops, using the tool's fortune level and costing one durability. It is available on `sword` and `harvest` tools only. When `path` and `till` are both configured, the first right-click on grass makes a grass path and the second tills that path into farmland, costing one durability per conversion.

## Assets

Paths below are relative to a namespace root. The client mounts `config/tinkersschema/resources/` as a resource pack, so the namespace lives at `config/tinkersschema/resources/assets/<namespace>/`. A normal resource pack and Resource Loader's `resources/<namespace>/` layout keep working unchanged. The namespace is the one in the tool's `id`, so `tinkersschema:pickaxe_axe` reads from `assets/tinkersschema/`.

The folder is mounted when the game starts, and it is optional: without it the mod asks for nothing and the assets come from packs as before. Add it before launching, or restart after you create it.

| Path | Purpose |
|---|---|
| `models/item/tools/<tool_name>.tcon.json` | Layered tool model |
| `models/item/tools/<tool_name>.mod.json` | Modifier overlay map (optional) |
| `textures/items/tools/<tool_name>/<layer>.png` | Grayscale layer textures (16×16) |
| `lang/<locale>.lang` | Tool name and description |

Textures are grayscale; Tinkers' Construct applies material colors at render time.

### Modifier Overlays

Tinkers' Construct indexes its own modifier textures by tool name, and those tables only list the built-in tools, so a custom tool name never matches them. A `.mod.json` beside the tool model supplies the mapping for that tool — for `tinkersschema:pickaxe_axe` that is `assets/tinkersschema/models/item/tools/pickaxe_axe.mod.json`:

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

- **Next**: Custom tool parts will be registerable from JSON; currently only vanilla Tinkers' parts can be used
- Armor is not planned: Tinkers' Construct has no armor system on 1.12.2

## License

MIT (mod code). ForgeDevEnv template by CleanroomMC retains its own MIT license.