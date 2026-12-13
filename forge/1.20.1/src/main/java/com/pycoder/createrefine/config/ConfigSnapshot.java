package com.pycoder.createrefine.config;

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
}
