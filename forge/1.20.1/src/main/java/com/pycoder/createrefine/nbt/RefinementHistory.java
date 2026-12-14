package com.pycoder.createrefine.nbt;

import com.pycoder.createrefine.probability.RefinementOutcome;
import com.pycoder.createprobabilitytuning.nbt.ProcessData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Compatibility facade over CPT's per-item, per-recipe process history. */
public final class RefinementHistory {
    private RefinementHistory() { }

    public static int consecutiveMisses(ItemStack stack, ResourceLocation recipeId) {
        return ProcessData.readAttempts(stack, recipeId);
    }

    /** Mirrors CPT semantics: only MISS increments; success clears; terminal failure leaves history unchanged. */
    public static int commitAttemptResult(ItemStack stack, ResourceLocation recipeId,
                                          RefinementOutcome outcome, int maxMisses) {
        if (stack == null || stack.isEmpty()) return 0;
        if (outcome == RefinementOutcome.SUCCESS || outcome == RefinementOutcome.CRITICAL_SUCCESS) {
            ProcessData.clear(stack, recipeId);
            return 0;
        }
        if (outcome == RefinementOutcome.MISS) {
            ProcessData.withFailure(stack, recipeId);
            return ProcessData.readAttempts(stack, recipeId);
        }
        return ProcessData.readAttempts(stack, recipeId);
    }

    public static void remove(ItemStack stack, ResourceLocation recipeId) {
        ProcessData.clear(stack, recipeId);
    }
}
