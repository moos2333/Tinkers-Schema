# Changelog

## 0.7.2

- The lunge charge effect no longer forces the sprinting state, avoiding an unnecessary movement-speed attribute modifier and matching the Tinkers' Construct longsword.

## 0.7.1

- Build fix: removed the stale `MixinConfigs` manifest attribute (`mixins.tinkersschema.json` does not exist in the jar). MixinBooter 12+ refuses to launch when a declared config is missing. No gameplay changes; all 0.7.0 features are included.


## 0.7.0

- Added `abilities.disableShield` for `sword` and `harvest` tools: an empty block that lets the tool knock away a raised shield, like a vanilla axe.
- Ability configuration is reorganised by what abilities do. `till` and `path` become a single `ground` block with `mode: "till" | "path" | "both"`; `rightClick` with `type` becomes `charge` with `effect`. The old keys still load for one version and log a deprecation warning. See the wiki Abilities page for the full reference.
- Fixed charged slam skipping its exhaustion, cooldown and durability cost when the target blocked the hit with a shield.
- Fixed trait hit effects receiving the actual damage instead of the calculated damage, matching Tinkers' Construct's attack flow.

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
