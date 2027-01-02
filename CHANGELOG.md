# Changelog

## 0.9.2

- Materials accept an optional `smeltery` flag: when `false`, no melting or casting recipes are registered for the material — no item melting or cast-back, no tool part melting or casting, and the material is not castable (the part builder route is unaffected). The inline fluid itself, if configured, is still created. Omitted, everything registers as before.
- Materials accept an optional `base` value scaling the standard item form amounts with the ingot as the baseline (144): every form's amount scales by the same factor (e.g. `288` doubles all material amounts, `nugget` base/9, `block` ×9, `shard` /2, `fragment` /4, `gem` ×4.625); omitted, the standard amounts apply unchanged (ingot 144). Scaling applies to part-builder crafting, full item ID melting and the full-item-ID cast-back cycle; fractional results round down for melting and up for casting and part building. Ore dictionary suffix sources keep Tinkers' standard smelting amounts in the smeltery.

## 0.9.1

- Material `traits` accepts an object form keyed by part name (`head`, `handle`, `extra`, `bow`, `bowstring`, `shaft`, `fletching`, `core`, `plates`, `trim`) to bind traits to specific parts via `Material.addTrait(trait, stats)`; the special key `all` inside the object binds universally (same as the flat array form), and the flat array form still binds to every part as before. As in Tinkers' Construct itself, part-specific traits replace universal traits on that part.
- Inline fluid display names derive through a per-language template: the new optional `fluid.prefix` accepts a single template (`"Molten %s"`) or a language map (`{"en_us": "Molten %s", "zh_cn": "熔融%s"}`) applied to the material inline name, with `%s` as the placeholder and missing languages falling back to the defaults. The defaults now follow `type`: `molten` and `stone` use `Molten %s` / `熔融%s`, `liquid` keeps the bare material name.
- Materials accept an optional `craftable` flag: `false` keeps items as melting sources and the representative item while closing the part builder (castable-only, matching Pewter's craftable=false behavior), `true` opens the part builder even without items; omitted, items decide as before.
- Full item ID sources with a fluid now complete the standard Tinkers' metal cycle: after melting, `nugget` and `ingot` forms are castable back on the casting table with Tinkers' nugget and ingot casts (16 / 144) and `block` forms in the casting basin without a cast (1296); other forms melt only. Ore dictionary suffix sources were already fully covered by Tinkers' own cycle.

## 0.9.0

- Material `looks` supports a `suffix` (alias `variant`) for Tinkers' part texture variants — e.g. `contrast` (flint/obsidian) and `bone_base` (bone) — via `MaterialRenderInfo.setTextureSuffix`; a client reload listener re-applies `looks` after Tinkers' resource reload, installed only when `looks` is used.
- Material `items` values may now be arrays to declare multiple item sources for one form, and full item IDs accept a metadata suffix (`biomesoplenty:gem:1`, `0`–`32767`); the first `ingot` source becomes the representative item. Invalid or non-string sources are skipped with a warning.
- Materials can create a dedicated fluid inline: set `fluid` to an object (`{}` for defaults) to register a Forge fluid using the material id, inheriting the material color and deriving `Molten <Name>` / `熔融<名称>` from the material inline name; `fluid` as a string still references an existing fluid. Physical properties default to vanilla lava (temperature 1300, luminosity 15, density 3000, viscosity 6000), with viscosity clamped to at least 200 to avoid zero-tick block updates. Optional placeable block, universal bucket, Tinkers' grayscale textures (referenced at runtime, never bundled), and full smelting and casting integration come automatically. With no inline fluid, no fluid class is loaded and no event listener is attached.
- Added custom tool parts: `config/tinkersschema/parts/*.json` registers a part on an existing Tinkers' part type with a required `cost` and an optional inline display name; tool JSONs reference it as `tinkersschema:<id>`. The stencil is issued automatically when a registered tool uses the part, and melting and casting recipes for every material apply without extra configuration. All item models, textures and lang entries are player-managed resources; a missing part model is reported and skipped. Materials without a fluid now also receive their representative item.
- Part `cost` values accept a readable "count + unit" form alongside the raw number: `"0.5 ingot"`, `"ingot"`, `"2 nugget"`, with the units `nugget` (16), `fragment` (36), `shard` (72), `ingot` (144), `gem` (666) and `block` (1296) plus Chinese aliases; non-integer results are rejected with a warning.
- Added custom materials: `config/tinkersschema/materials/*.json` registers a Tinkers' Construct material by binding items and fluids (existing ones or inline fluids from the material's `fluid` object). Item sources use the standard material forms `ingot`, `nugget`, `block`, `shard`, `fragment` and `gem` at their usual values, given as an ore dictionary suffix or a full item ID; the `ingot` entry doubles as the representative item. A material with items is craftable, one with a fluid is castable and its items melt into that fluid, and both routes work together. Full item IDs and trait references resolve after all mods load, so mod load order never matters.
- Material identifiers now strictly require lowercase letters, digits and underscores (`[a-z0-9_]+`) and are no longer silently lowercased or stripped; a single-material file may omit `id` and use its file name as the id, while invalid names are skipped with a warning.
- Material `handle.durability` and `extra.durability` now accept negative values to reduce total tool durability, instead of being clamped to zero.
- Added optional `looks` to material JSON, selecting Tinkers' Construct's client-side material renderers: `metal` (default, with `shininess`/`brightness`/`hueshift` like Pewter), `metal_textured`, `multicolor`, `inverse_multicolor` and `block`. Render info is applied only on the client; omitted `looks` keeps the standard color tint, and the server never loads renderer classes.
- Materials support the full stat set (`head`, `handle`, `extra`, `bow`, `bowstring`, `shaft`, `fletching`), default traits, hex or named colors, and inline display names with `material.<id>.name` / `material.<id>.prefix` as the lang-key fallback.
- Optional Construct's Armory (ConArm) integration: `stats.armor` adds `core`, `plates` and `trim` armor stats to a material through ConArm's public API, so its armor parts accept the material. Nothing of ConArm is loaded, parsed or registered when ConArm is absent — no ConArm class is touched, the block is ignored with a warning and the rest of the material loads normally.
- Tool JSONs accept an optional `desc` in the same format as trait text: a plain string, a map of language codes, or a `@<lang key>` reference, with `\\n` line breaks and immediate language switching. Omitted descriptions keep using the standard `item.<namespace>.<id>.desc` lang key.

## 0.8.5

- Guarded charged ability release against broken tools: if a tool breaks mid-charge, releasing it no longer triggers the lunge, slam, boost or potion effect.
- Trait condition checks now skip unset state flags entirely, making per-hit and per-mining evaluations cheaper for traits that only use a few conditions.
- Inline tool names skip per-call set allocation when the tool has a single repair part.

## 0.8.4

- Fixed inline tool `name` dropping the usual material prefix from item names (e.g. `Paper War Club`); material naming now matches standard Tinkers' Construct tools again.

## 0.8.3

- Added `afterhit.fire` to custom traits: sets the victim on fire for a configurable number of seconds (`0`–`3600`) on a server-side hit, respecting fire immunity and fire protection enchantments.
- Custom traits can now carry their own `name` and `desc`, either as a plain string or a map of language codes, with `en_us` fallback and immediate response to language switches; omitted fields keep using the standard `modifier.<id>.name` / `.desc` lang keys.
- Tool JSONs accept an optional `name` in the same format, overriding the item tooltip, tool station and guide book title; omitted names keep using `item.<namespace>.<id>.name`. Both tools and traits support `@<lang key>` references.

## 0.8.2

- Expanded custom trait conditions with state flags, potion checks and killing-blow support, and shortened potion levels to `amp`. Health conditions are named `healthBelow` / `healthAbove` and `targetHealthBelow` / `targetHealthAbove`.
- `afterhit.healthPercentDelta` (formerly `healthPercent`) now scales by the target's max health as documented; `healthPercent` remains accepted as an alias.
- Added optional `scaling` to trait `damage` and `knockback` blocks: `targetHealth`, `targetMissingHealth`, `ownHealth` or `ownMissingHealth` scales only the `add.percent` term by the current health ratio, so bonuses grow or shrink with the attacker's or victim's health.
- `afterhit` health loss no longer kills: `healthDelta` and `healthPercentDelta` floor at 1 health, so finishes go through a normal `damage` hit with drops, kill credit and death events intact.
- Config resources can now live directly in `config/tinkersschema/resources/` under the `tinkersschema` namespace; the previous `assets/<namespace>/` layout still works.
- Hardened config loading: tool files with a UTF-8 BOM or values with stray whitespace load correctly, invalid tool IDs are skipped with a warning, and bow ammo lists resolve after all items are registered so load order no longer matters.

## 0.8.1

- Added `abilities.charge` with `effect: "potion"`, applying configurable potion effects to the user on release; duration scales with charge time and effects are applied on the server.

## 0.8.0

- Added JSON-defined custom traits in `config/tinkersschema/traits/*.json` (one trait per file, with the file name supplying the `id`, or an array of traits in one file). Each trait is a standalone, non-leveled trait organized into build-time blocks (`stats`, `enchants`) and runtime blocks (`damage`, `knockback`, `mining`, `durability`, `afterhit`). Runtime blocks share a `conditions` block with chance and state checks, and a formula with flat and panel-percentage additions; `afterhit` applies potions, healing and health changes only on real server-side hits. Names and descriptions use the standard Tinkers' Construct `modifier.<id>.name` / `.desc` localization keys.

## 0.7.3

- Added `abilities.harvest` on every tool type: right-click mature crops, reeds and nether wart to collect drops and replant the seed automatically, with configurable radius and fortune support.

## 0.7.2

- Ability keys are reorganised by what they do: `till` and `path` become one `ground` block with `mode: "till" | "path" | "both"`, and `rightClick` with `type` becomes `charge` with `effect`. Old keys still load with a deprecation warning; see the wiki Abilities page for the full reference.
- Added `abilities.disableShield` for `sword` and `harvest` tools: an empty block that lets the tool knock away a raised shield, like a vanilla axe.
- Fixed several combat issues: charged slam no longer skips its cost when the hit is blocked, trait hit effects receive the correct damage, and lunge no longer forces a sprint. Also fixed a launch failure on some setups.

## 0.6.0

- Swords and harvest tools can now hold right-click to charge a release ability: a forward lunge, a ranged slam, or a leap. The charge time, minimum charge, strength, range and cooldown are all configurable, and the slam damage applies the tool's traits.
- Swords and harvest tools can now shear sheep and other shearable entities through `abilities.shear`, collecting drops with the tool's fortune level.
- When `till` and `path` are both configured, right-clicking grass now makes a grass path first, and a second right-click tills that path into farmland.
- Swords and harvest tools can now attack with the tool in the off-hand through `abilities.offhand`. Damage comes from the off-hand tool alone, applies its traits, and leaves the target's invulnerability ticks untouched.

## 0.5.0

- Tool configs can now enable a sweeping attack with its own radius and damage multiplier. The ability works on every tool type, and tools without it keep their previous behaviour. A multiplier of 0 deals the same single point of damage as the Tinkers' Construct broadsword.
- Tool configs can also enable tilling and path-making through `till` and `path`. Both work on every tool type, affect an adjustable area, and keep the vanilla hoe and shovel behaviour along with their other mods' hooks.

## 0.4.0

- Tool assets can now live in `config/tinkersschema/resources/`, so a custom tool no longer needs Resource Loader to supply its model, textures or name. Resource Loader still works if you already use it.
- Per-part repair modifiers in a tool config now take effect. Before, the game ignored those values and always used the default repair rate.

## 0.3.2

- An empty chapter no longer appears in the Tinkers' book when the mod runs without any tool config, and a setup without configs adds nothing to the game.

## 0.3.1

- Repairing a tool no longer crashes the game when its config points at a part the tool does not have. Invalid entries are dropped at load time, and a tool left with none falls back to its first part.
