# Create: Refine Forge 1.20.1 — implementation plan

## Current scope

- Minecraft 1.20.1, Forge 47.x, Create 6.0.8.
- Independent CR project; CTH is not a required dependency.
- CR rules load from `config/create_refine.json`; every balance number belongs in the example config, not Java constants.
- Recipe input is a Minecraft item tag. Item tags constrain category (for example firearms versus melee weapons); equipment adapters separately validate that the requested stat can really be read and changed.
- Probability config is `(initial, changes)`, where changes are either a numeric list or a formula. Success p is sampled first; conditional failure q allocates the remaining `1-p`. A shared consecutive-miss count drives p and q. c and d remain fixed conditional chances; q governs the conditional failure/damage/destruction path.
- CR percentage refinements compound against the current effective value.

## Stages

1. Project bootstrap and the pure probability outcome core. **Started:** Forge project metadata, default config copy, curve model, and outcome policy exist.
2. Config parser, schema diagnostics, reload/sync, per-recipe NBT history, and `max_n` lifecycle.
3. Tag-based recipe indexing and preflight equipment-adapter validation; reject unsupported stats before fee, random rolls, or history mutation.
4. Create mechanical-press processing, output application, fees, and item-stack history.
5. Belt sanding/sandpaper and seven-step sequenced refining; retain optional Hand Made manual route without a CTH dependency.
6. Recipe/JEI presentation, diagnostics, documentation, then separately authorized build and in-game acceptance.

## Constraints and open implementation work

- Do not broaden firearm recipes to sword tags; distinct tags remain the matching boundary.
- Existing CR example JSON is illustrative tuning only; adjust its schema to the selected tuple representation and remove the obsolete probability-mode field before wiring it into runtime.
- No implementation or runtime acceptance is complete until the real Create machines process real equipment NBT.
- The GitHub repository does not exist yet and this environment has no authenticated `gh` session; this checkout is local-only until repository creation/push is available.
