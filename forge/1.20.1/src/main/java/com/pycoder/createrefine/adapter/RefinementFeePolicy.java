package com.pycoder.createrefine.adapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Resolves and applies regular and failure-specific durability fees. */
public final class RefinementFeePolicy {
    private RefinementFeePolicy() { }

    /** Validates both the regular processing fee and the optional terminal-failure surcharge. */
    public static List<String> inspect(ItemStack equipment, JsonObject definition) {
        ArrayList<String> issues = new ArrayList<>();
        inspectFee(equipment, definition, "fee", issues);
        inspectFee(equipment, definition, "failure_fee", issues);
        return List.copyOf(issues);
    }

    private static void inspectFee(ItemStack equipment, JsonObject definition, String key, List<String> issues) {
        JsonElement feesElement = definition.get(key);
        if (feesElement == null) return;
        if (!feesElement.isJsonArray()) {
            issues.add(key + " 必须是数组");
            return;
        }

        try {
            resolveCost(equipment, feesElement.getAsJsonArray(), key);
        } catch (IllegalArgumentException | ArithmeticException exception) {
            issues.add(exception.getMessage());
            return;
        }
        if (!equipment.isDamageableItem() && hasPositiveValue(feesElement.getAsJsonArray())) {
            issues.add("配方要求扣除耐久，但该装备没有可用的原生耐久值 (" + key + ")");
        }
    }

    /** Applies the normal wear charged for every completed refinement result. */
    public static boolean apply(ItemStack equipment, JsonObject definition) {
        return apply(equipment, definition, "fee");
    }

    /** Applies the additional wear charged only after a CPT terminal FAILURE result. */
    public static boolean applyFailure(ItemStack equipment, JsonObject definition) {
        return apply(equipment, definition, "failure_fee");
    }

    private static boolean apply(ItemStack equipment, JsonObject definition, String key) {
        JsonElement feesElement = definition.get(key);
        if (feesElement == null) return false;
        if (!feesElement.isJsonArray()) throw new IllegalArgumentException(key + " 必须是数组");
        JsonArray fees = feesElement.getAsJsonArray();
        if (fees.isEmpty()) return false;
        long cost = resolveCost(equipment, fees, key);
        if (cost <= 0) return false;

        long resultingDamage = (long) equipment.getDamageValue() + cost;
        if (resultingDamage >= equipment.getMaxDamage()) {
            equipment.shrink(equipment.getCount());
            return true;
        }
        equipment.setDamageValue((int) resultingDamage);
        return false;
    }

    private static long resolveCost(ItemStack equipment, JsonArray fees, String key) {
        long total = 0;
        for (int index = 0; index < fees.size(); index++) {
            String location = key + "[" + index + "]";
            JsonElement entry = fees.get(index);
            if (!entry.isJsonObject()) throw new IllegalArgumentException(location + " 必须是对象");
            JsonObject fee = entry.getAsJsonObject();
            String type = requiredString(fee, "type", location);
            if (!"durability".equals(type)) {
                throw new IllegalArgumentException(location + ".type 当前只支持 durability");
            }
            String mode = fee.has("mode") ? requiredString(fee, "mode", location) : "flat";
            JsonElement valueElement = fee.get("value");
            if (valueElement == null || !valueElement.isJsonPrimitive()
                    || !valueElement.getAsJsonPrimitive().isNumber()) {
                throw new IllegalArgumentException(location + ".value 必须是非负数值");
            }
            double value = valueElement.getAsDouble();
            if (!Double.isFinite(value) || value < 0.0) {
                throw new IllegalArgumentException(location + ".value 必须是非负有限数值");
            }

            long points;
            if ("flat".equals(mode)) {
                if (value != Math.rint(value) || value > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException(location + ".value 在 flat 模式下必须是有效整数");
                }
                points = (long) value;
            } else if ("percent".equals(mode)) {
                if (value > 1.0) throw new IllegalArgumentException(location + ".value 在 percent 模式下必须位于 [0,1]");
                points = (long) Math.ceil(equipment.getMaxDamage() * value);
            } else {
                throw new IllegalArgumentException(location + ".mode 只支持 flat 或 percent");
            }
            total = Math.addExact(total, points);
        }
        return total;
    }

    private static boolean hasPositiveValue(JsonArray fees) {
        for (JsonElement entry : fees) {
            if (!entry.isJsonObject()) continue;
            JsonElement value = entry.getAsJsonObject().get("value");
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                    && value.getAsDouble() > 0.0) return true;
        }
        return false;
    }

    private static String requiredString(JsonObject object, String key, String location) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) {
            throw new IllegalArgumentException(location + "." + key + " 必须是非空字符串");
        }
        return value.getAsString();
    }
}