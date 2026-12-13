package com.pycoder.createrefine.config;

import com.pycoder.createrefine.adapter.RefinementPreflight;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public record ConfigSnapshot(int schemaVersion, Map<String, ConfiguredRefinement> recipes,
                             List<String> diagnostics) {
    public ConfigSnapshot {
        recipes = Map.copyOf(recipes);
        diagnostics = List.copyOf(diagnostics);
    }

    public static ConfigSnapshot empty() {
        return new ConfigSnapshot(1, Map.of(), List.of());
    }

    /** Returns tag-matching refinements in descending configured priority, then stable ID order. */
    public List<ConfiguredRefinement> matchingInput(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return List.of();
        return recipes.values().stream()
                .filter(refinement -> refinement.matchesInput(stack))
                .sorted(Comparator.comparingInt(ConfiguredRefinement::priority).reversed()
                        .thenComparing(refinement -> refinement.id().toString()))
                .toList();
    }

    /** Returns tag matches together with fail-closed adapter validation for all configured effects. */
    public List<RefinementPreflight.Candidate> preflightMatchingInput(ItemStack stack) {
        return matchingInput(stack).stream()
                .map(refinement -> new RefinementPreflight.Candidate(refinement,
                        RefinementPreflight.inspect(stack, refinement.definition())))
                .toList();
    }
}
