# Create: Refine Forge 1.20.1 — implementation plan

## Current scope

- Minecraft 1.20.1, Forge 47.x, Create 6.0.8.
- Independent CR project; CTH is not a required dependency.
- CR rules load from `config/create_refine.json`; every balance number belongs in the example config, not Java constants.
- Recipe input is a Minecraft item tag. Item tags constrain category (for example firearms versus melee weapons); equipment adapters separately validate that the requested stat can really be read and changed.
- Probability config is `(initial, changes)`, where changes are either a numeric list or a formula. Success p is sampled first; conditional failure q allocates the remaining `1-p`. A shared consecutive-miss count drives p and q. c and d remain fixed conditional chances; q governs the conditional failure/damage/destruction path.
- CR percentage refinements compound against the current effective value.

## Stages

1. Project bootstrap and the pure probability outcome core. **Implemented in source:** Forge project metadata, default config copy, curve model, and outcome policy exist. Runtime acceptance remains pending.
2. Config parser, schema diagnostics, reload, per-recipe NBT history, and `max_n` lifecycle. **Runtime foundation implemented:** typed config loading, per-recipe diagnostics, last-known-good reload behavior, history helpers, a decision service that reads history and rolls only after preflight, and an effect applier that applies rolled results to a disposable output copy. The single-step Create press transaction is wired for world and belt inputs; the `max_n` lifecycle still needs runtime verification there and is not active on the other planned routes.
3. Tag-based recipe indexing and preflight equipment-adapter validation; reject unsupported stats before fee, random rolls, or history mutation. **Partial source work:** config definitions require a syntactically valid item-tag input, expose a tag matcher, parse optional integer priority, and `ConfigSnapshot.matchingInput` returns tag-matching candidates in deterministic priority/ID order. Built-in firearm and melee/tool tags now keep those input categories separate, with datapack extension points. A compatibility adapter registry and fail-closed effect preflight validate every configured numeric/trait outcome before `RefinementAttemptService` consumes randomness. No equipment adapters are registered yet, so example recipes with stat effects continue to fail closed until an adapter is supplied.
4. Create mechanical-press processing, output application, fees, and item-stack history. The decision/effect boundary snapshots and revalidates the exact input stack (item, count, and NBT). Configured `durability` fees apply to the processed weapon's output copy when a non-destroyed attempt settles; a fee that exhausts durability consumes the weapon. A Create press mixin connects configured single-step press routes for world and belt inputs, including per-item handling when the press runs in bulk. Basin processing and full Create transaction/runtime acceptance remain open.
5. Belt sanding/sandpaper and seven-step sequenced refining; retain optional Hand Made manual route without a CTH dependency.
6. Recipe/JEI presentation, diagnostics, documentation, then separately authorized build and in-game acceptance.

## Constraints and open implementation work

- Do not broaden firearm recipes to sword tags; distinct tags remain the matching boundary.
- Built-in `create_refine:firearms` includes TaCZ's shared gun item only when TaCZ is present; built-in melee/tool categories use vanilla tool tags and remain separate. Modpacks may extend both tags with datapacks.
- CR example JSON is illustrative tuning only. It uses `(initial, changes)` tuples; arrays infer discrete changes and formula strings infer continuous changes. An empty array means a fixed probability.
- No implementation or runtime acceptance is complete until the real Create machines process real equipment NBT.
- `fee.durability` targets the processed weapon and is charged at settlement on success, critical success, miss, and damage outcomes. A destroyed outcome already deletes the weapon, so no separate durability charge is applied. `flat` is an integer durability-point cost; `percent` is a fraction of the weapon's maximum durability rounded up to whole points. Non-damageable weapons with a positive durability fee fail preflight before probability is rolled.
- The public GitHub repository `PycodersMod/CreateRefine` exists. Bootstrap is on `codex/forge-1.20.1-bootstrap`; the probability runtime work is being prepared on `codex/forge-1.20.1-probability-runtime`.
