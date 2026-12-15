# Equipment stat adapter research

## Current CR boundary

CR exposes `RefinementStatAdapter` and a registry. An adapter must:

- answer whether a specific stack supports each requested numeric or trait effect;
- keep support checks side-effect free;
- apply changes only to a disposable working copy;
- let CR reject unsupported effects before it charges durability, rolls probability, or edits CPT history.

No concrete adapter is registered on the CR CPT integration branch yet. Until one is added, recipes with non-empty stat or trait effect arrays correctly fail preflight.

## Tetra 1.20 source findings

The upstream Tetra 1.20 source exposes computed modular-item attributes through `IModularItem#getAttributeModifiers(ItemStack)`. That result is assembled from the item's installed modules, item effects, and synergies. It is a read API; it does not provide a general setter for arbitrary per-stack attribute values.

Tetra does expose constrained mutation APIs:

- `ItemModule#setTweakStep(ItemStack, tweakKey, step)` changes a tweak already defined by that module variant.
- `ItemModuleMajor.addImprovement(ItemStack, slot, improvement, level)` applies an improvement only when that exact module slot accepts the named improvement and level.

Therefore a generic CR numeric effect such as `melee_damage + 5` cannot safely be implemented by writing an arbitrary NBT number and claiming Tetra's effective stat changed. A Tetra adapter can safely use native tweaks or improvements only when the CR effect schema identifies a valid module slot and a supported Tetra key/level. A generic additive overlay would require a separate integration point in Tetra's effective-attribute calculation.

## Implementation boundary

Before adding a concrete adapter, its JSON contract must specify:

1. Which stat identifiers it owns and their units.
2. How the effect selects an item, module slot, tweak, or improvement.
3. Whether `percent` uses the current computed value, a base value, or a fixed attribute base.
4. How changes persist through Tetra module changes and item replacement.
5. Which trait operations are valid and what fields they require.

An adapter must not report an effect as supported merely because the stack has a Tetra item type; it must confirm that the exact stack and requested effect can be applied.

## Upstream references

- Tetra `IModularItem`: https://github.com/mickelus/tetra/blob/1.20/src/main/java/se/mickelus/tetra/items/modular/IModularItem.java
- Tetra `ItemModule`: https://github.com/mickelus/tetra/blob/1.20/src/main/java/se/mickelus/tetra/module/ItemModule.java
- Tetra `ItemModuleMajor`: https://github.com/mickelus/tetra/blob/1.20/src/main/java/se/mickelus/tetra/module/ItemModuleMajor.java
