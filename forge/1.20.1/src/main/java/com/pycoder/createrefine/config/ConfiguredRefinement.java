package com.pycoder.createrefine.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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

    public String failureHandlerId() {
        JsonElement handler = definition.get("failure_handler");
        return handler == null || handler.isJsonNull() ? null : handler.getAsString();
    }

    public boolean matchesInput(ItemStack stack) {
        return !stack.isEmpty() && stack.is(inputTag);
    }

    /** Only single-step recipes declare direct machine routes; sequenced routes are evaluated as a whole. */
    public boolean supportsSingleRoute(String adapterId) {
        JsonElement recipeElement = definition.get("recipe");
        if (recipeElement == null || !recipeElement.isJsonObject()) return false;
        JsonObject recipe = recipeElement.getAsJsonObject();
        JsonElement recipeType = recipe.get("type");
        if (recipeType == null || !recipeType.isJsonPrimitive()
                || !recipeType.getAsJsonPrimitive().isString()
                || !"single".equals(recipeType.getAsString())) return false;
        JsonElement routesElement = recipe.get("routes");
        if (routesElement == null || !routesElement.isJsonArray()) return false;
        JsonArray routes = routesElement.getAsJsonArray();
        for (JsonElement routeElement : routes) {
            if (!routeElement.isJsonObject()) continue;
            JsonObject route = routeElement.getAsJsonObject();
            if (route.has("adapter") && route.get("adapter").isJsonPrimitive()
                    && route.get("adapter").getAsJsonPrimitive().isString()
                    && adapterId.equals(route.get("adapter").getAsString())) return true;
        }
        return false;
    }
}
