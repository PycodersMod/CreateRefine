package com.pycoder.createrefine.processing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pycoder.createprobabilitytuning.api.FailureContext;
import com.pycoder.createprobabilitytuning.api.FailureResult;
import com.pycoder.createrefine.CreateRefine;
import com.pycoder.createrefine.adapter.RefinementFeePolicy;
import com.pycoder.createrefine.adapter.RefinementStatAdapters;
import com.pycoder.createrefine.config.ConfiguredRefinement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** CR's registered policy for the CPT FAILURE result. */
public final class RefinementFailureHandler {
    public static final String ID = "create_refine:refinement_failure";

    private RefinementFailureHandler() { }

    public static FailureResult handle(FailureContext context) {
        if (context == null || context.level() == null || context.level().isClientSide
                || !(context.level() instanceof ServerLevel level)) {
            return FailureResult.consume();
        }
        ConfiguredRefinement refinement = CreateRefine.config().recipes()
                .get(context.recipeId().toString());
        if (refinement == null) return FailureResult.consume();

        JsonObject definition = refinement.definition();
        double destructionChance = refinement.probability().destructionChance();
        if (level.random.nextDouble() < destructionChance && deletesOnDestruction(definition)) {
            return FailureResult.consume();
        }

        ItemStack workingCopy = context.input().copyWithCount(1);
        try {
            applyEffects(workingCopy, definition.getAsJsonArray("failure_numeric"), true);
            applyEffects(workingCopy, definition.getAsJsonArray("failure_traits"), false);
            RefinementFeePolicy.apply(workingCopy, definition);
        } catch (RuntimeException exception) {
            return FailureResult.consume();
        }
        return workingCopy.isEmpty() ? FailureResult.consume() : FailureResult.replace(workingCopy);
    }

    private static boolean deletesOnDestruction(JsonObject definition) {
        JsonElement element = definition.get("destruction");
        if (element == null || !element.isJsonObject()) return true;
        JsonElement type = element.getAsJsonObject().get("type");
        return type == null || !type.isJsonPrimitive()
                || !"preserve".equals(type.getAsString());
    }

    private static void applyEffects(ItemStack stack, JsonElement effects, boolean numeric) {
        if (effects == null || !effects.isJsonArray()) return;
        for (JsonElement entry : effects.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw new IllegalArgumentException("失败效果必须是对象");
            JsonObject effect = entry.getAsJsonObject();
            if (numeric) RefinementStatAdapters.applyNumeric(stack, effect, 1.0);
            else RefinementStatAdapters.applyTrait(stack, effect, 1.0);
        }
    }
}
