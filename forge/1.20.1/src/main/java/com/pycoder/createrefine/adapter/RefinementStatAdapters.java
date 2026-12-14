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

    public static void applyNumeric(ItemStack workingCopy, JsonObject effect, double multiplier) {
        String statId = effect.get("stat").getAsString();
        for (RefinementStatAdapter adapter : ADAPTERS) {
            if (!safelySupportsNumeric(adapter, workingCopy, statId)) continue;
            adapter.applyNumeric(workingCopy, effect.deepCopy(), multiplier);
            return;
        }
        throw new IllegalStateException("没有装备适配器可应用数值属性: " + statId);
    }

    public static void applyTrait(ItemStack workingCopy, JsonObject effect, double multiplier) {
        String traitId = effect.get("trait").getAsString();
        String operation = effect.get("operation").getAsString();
        String scope = effect.has("scope") ? effect.get("scope").getAsString() : "item";
        for (RefinementStatAdapter adapter : ADAPTERS) {
            if (!safelySupportsTrait(adapter, workingCopy, traitId, operation, scope, effect)) continue;
            adapter.applyTrait(workingCopy, effect.deepCopy(), multiplier);
            return;
        }
        throw new IllegalStateException("没有装备适配器可应用特性: " + traitId);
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
