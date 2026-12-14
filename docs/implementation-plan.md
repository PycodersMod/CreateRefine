# Create: Refine Forge 1.20.1 — implementation plan

## Current scope

- Minecraft 1.20.1, Forge 47.x, Create 6.0.8; CR is an addon that requires CPT 1.0.0.
- CR rules load from `config/create_refine.json`; balance numbers remain in JSON, not Java constants.
- Recipe input is a Minecraft item tag. Equipment adapters validate that requested stats can actually be read and changed.
- CR stores its own per-refinement recipe parameters, but uses CPT's public `ProbabilityCurve` for success/failure probability calculations and CPT `ProcessData` for per-item, per-recipe attempt history.
- CPT `SUCCESS`, `MISS`, and `FAILURE` are the primary outcomes. CR specializes success with a critical-success split and dispatches CPT failure through a registered CR `failure_handler`. CPT's default handler remains input consumption.

## Stages

1. Project bootstrap and CR recipe schema. **Implemented in source:** Forge project metadata, default config copy, tag-based recipe definitions, and outcome effects exist.
2. CPT integration. **Source work in progress:** CPT is a required build/runtime dependency; CR parses probability tuples into CPT's curve type, uses CPT process history, and registers a CR handler selected by each CR recipe's `failure_handler`. Local compile and runtime acceptance remain pending.
3. Tag-based recipe indexing and preflight equipment-adapter validation; reject unsupported stats before fee, random rolls, or history mutation. **Partial source work:** config definitions require a syntactically valid item-tag input, expose a tag matcher, parse optional integer priority, and sort candidates deterministically. Built-in firearm and melee/tool tags remain separate. No equipment adapters are registered yet, so example recipes with stat effects fail closed until an adapter is supplied.
4. Create mechanical-press processing, output application, fees, and item-stack history. The press mixin connects configured single-step press routes for world and belt inputs, including per-item handling in bulk. It passes level, position, and route context into CPT failure dispatch. Basin processing and full Create transaction/runtime acceptance remain open.
5. Belt sanding/sandpaper and seven-step sequenced refining; retain optional Hand Made manual routes without making CTH a dependency.
6. Recipe/JEI presentation, diagnostics, documentation, then local build and in-game acceptance.

## Constraints and open implementation work

- Do not broaden firearm recipes to sword tags; distinct tags remain the matching boundary.
- Built-in `create_refine:firearms` includes TaCZ's shared gun item only when TaCZ is present; built-in melee/tool categories use vanilla tool tags and remain separate. Modpacks may extend both tags with datapacks.
- CR example JSON is illustrative tuning only. It uses `[initial, changes]` tuples; arrays infer discrete changes and formula strings infer continuous changes. CPT provides both implementations.
- Each CR recipe can set `failure_handler`. If it names an unregistered ID, CR rejects that recipe with a diagnostic. If the field is absent, CPT's default consume-input behavior applies.
- CR's registered default handler receives CPT's failure context, applies CR failure effects and its configured destruction chance, and returns `consume`, `retain`, or `replace` through CPT's `FailureResult`. Failure handlers must operate on copied stacks and must not cause world-side effects during simulated processing.
- CPT process history increments on `MISS`, clears on success, and remains unchanged on terminal `FAILURE`; CR follows those semantics.
- `fee.durability` targets the processed weapon and is charged at settlement on surviving outcomes. A destroyed outcome consumes the weapon, so no separate durability charge is observable. `flat` is an integer point cost; `percent` is a fraction of maximum durability rounded up. Non-damageable items with a positive durability fee fail preflight before probability is rolled.
- Optional `failure_fee` uses the same durability-fee entry schema as `fee`; it is applied after the regular `fee` only when a CPT terminal `FAILURE` result survives CR's destruction roll. This supports normal wear plus an additional failure penalty. Positive fees on non-damageable equipment fail preflight before probability is rolled.
- No implementation or runtime acceptance is complete until real Create machines process real equipment NBT.

## Repository branches

- CPT v1.0.0 source: `PycodersMod/CreateProbabilityTuning`, main branch.
- CR integration work: `codex/cr-cpt-v1.0.0-integration`, based on `codex/forge-1.20.1-probability-runtime`.
