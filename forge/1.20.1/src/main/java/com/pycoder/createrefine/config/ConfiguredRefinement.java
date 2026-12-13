package com.pycoder.createrefine.config;

import com.google.gson.JsonObject;
import com.pycoder.createrefine.probability.RefinementProbabilityConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record ConfiguredRefinement(ResourceLocation id, TagKey<Item> inputTag, int priority, JsonObject definition,
                                   RefinementProbabilityConfig probability) {
    public ConfiguredRefinement {
        definition = definition.deepCopy();
    }

    @Override
    public JsonObject definition() {
        return definition.deepCopy();
    }

    public boolean matchesInput(ItemStack stack) {
        return !stack.isEmpty() && stack.is(inputTag);
    }
}
