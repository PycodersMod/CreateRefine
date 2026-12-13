package com.pycoder.createrefine.adapter;

import com.google.gson.JsonObject;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Thread-safe registry for optional equipment compatibility adapters. */
public final class RefinementStatAdapters {
    private static final CopyOnWriteArrayList<RefinementStatAdapter> ADAPTERS = new CopyOnWriteArrayList<>();

    private RefinementStatAdapters() { }

    /**
     * Registers one adapter. Duplicate IDs are rejected so one compatibility mod cannot silently
     * replace another mod's handling rules.
     */
    public static boolean register(RefinementStatAdapter adapter) {
        if (adapter == null || adapter.id() == null || adapter.id().isBlank()) return false;
        synchronized (ADAPTERS) {
            if (ADAPTERS.stream().anyMatch(existing -> existing.id().equals(adapter.id()))) return false;
            return ADAPTERS.addIfAbsent(adapter);
        }
    }

    public static List<RefinementStatAdapter> snapshot() {
        return List.copyOf(ADAPTERS);
    }

    public static boolean supportsNumeric(ItemStack stack, String statId) {
        return stack != null && !stack.isEmpty()
                && ADAPTERS.stream().anyMatch(adapter -> safelySupportsNumeric(adapter, stack, statId));
    }

    public static boolean supportsTrait(ItemStack stack, String traitId, String operation,
                                        String scope, JsonObject effect) {
        return stack != null && !stack.isEmpty()
                && ADAPTERS.stream().anyMatch(adapter -> safelySupportsTrait(
                        adapter, stack, traitId, operation, scope, effect));
    }

    private static boolean safelySupportsNumeric(RefinementStatAdapter adapter, ItemStack stack, String statId) {
        try {
            return adapter.supportsNumeric(stack, statId);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static boolean safelySupportsTrait(RefinementStatAdapter adapter, ItemStack stack,
                                                String traitId, String operation, String scope, JsonObject effect) {
        try {
            return adapter.supportsTrait(stack, traitId, operation, scope, effect.deepCopy());
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
