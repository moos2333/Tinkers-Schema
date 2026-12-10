# Changelog

## 0.6.0

- Swords and harvest tools can now hold right-click to charge a release ability: a forward lunge, a ranged slam, or a leap. The charge time, minimum charge, strength, range and cooldown are all configurable, and the slam damage applies the tool's traits.
- Swords and harvest tools can now shear sheep and other shearable entities through `abilities.shear`, collecting drops with the tool's fortune level.
- When `till` and `path` are both configured, right-clicking grass now makes a grass path first, and a second right-click tills that path into farmland.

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

