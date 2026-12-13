package com.pycoder.createrefine.config;

import com.google.gson.JsonObject;
import com.pycoder.createrefine.probability.RefinementProbabilityConfig;

public record ConfiguredRefinement(String id, JsonObject definition,
                                   RefinementProbabilityConfig probability) {
    public ConfiguredRefinement {
        definition = definition.deepCopy();
    }

    @Override
    public JsonObject definition() {
        return definition.deepCopy();
    }
}
