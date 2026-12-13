package com.pycoder.createrefine.nbt;

import com.pycoder.createrefine.probability.RefinementOutcome;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** Per-item, per-logical-recipe consecutive unsuccessful-attempt history. */
public final class RefinementHistory {
    private static final String ROOT_KEY = "create_refine_history";

    private RefinementHistory() { }

    public static int consecutiveMisses(ItemStack stack, ResourceLocation recipeId) {
        if (stack.isEmpty() || !stack.hasTag()) return 0;
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(ROOT_KEY, Tag.TAG_COMPOUND)) return 0;
        CompoundTag history = root.getCompound(ROOT_KEY);
        String key = recipeId.toString();
        return history.contains(key, Tag.TAG_INT) ? Math.max(0, history.getInt(key)) : 0;
    }

    /** Call only after the complete processing transaction has committed. */
    public static int commitAttemptResult(ItemStack stack, ResourceLocation recipeId,
                                          RefinementOutcome outcome, int maxMisses) {
        if (stack.isEmpty()) return 0;
        Objects.requireNonNull(outcome, "outcome");
        if (maxMisses < 0) throw new IllegalArgumentException("maxMisses 不能为负数");

        int previous = consecutiveMisses(stack, recipeId);
        boolean success = outcome == RefinementOutcome.SUCCESS
                || outcome == RefinementOutcome.CRITICAL_SUCCESS;
        boolean destroyed = outcome == RefinementOutcome.DESTROYED;
        boolean terminalSurvivor = maxMisses > 0 && previous >= maxMisses - 1;
        if (success || destroyed || terminalSurvivor) {
            remove(stack, recipeId);
            return 0;
        }

        int updated = Math.incrementExact(previous);
        stack.getOrCreateTagElement(ROOT_KEY).putInt(recipeId.toString(), updated);
        return updated;
    }

    public static void remove(ItemStack stack, ResourceLocation recipeId) {
        if (!stack.hasTag()) return;
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(ROOT_KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag history = root.getCompound(ROOT_KEY);
        history.remove(recipeId.toString());
        if (history.isEmpty()) root.remove(ROOT_KEY);
    }
}
