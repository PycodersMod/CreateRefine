package com.pycoder.createrefine.adapter;

import com.google.gson.JsonObject;
import net.minecraft.world.item.ItemStack;

/** Compatibility boundary for equipment stats owned by other mods. */
public interface RefinementStatAdapter {
    /** Stable adapter ID used for diagnostics and duplicate registration checks. */
    String id();

    /** Must be side-effect-free; true means this exact stack exposes the named numeric stat. */
    boolean supportsNumeric(ItemStack stack, String statId);

    /** Must be side-effect-free; true means this exact stack supports the requested trait operation. */
    boolean supportsTrait(ItemStack stack, String traitId, String operation, String scope, JsonObject effect);

    /** Applies a preflighted numeric effect to a disposable working copy. */
    void applyNumeric(ItemStack workingCopy, JsonObject effect, double multiplier);

    /** Applies a preflighted trait effect to a disposable working copy. */
    void applyTrait(ItemStack workingCopy, JsonObject effect, double multiplier);
}
