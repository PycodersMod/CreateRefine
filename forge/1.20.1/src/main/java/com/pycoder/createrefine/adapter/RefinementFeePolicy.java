package com.pycoder.createrefine.adapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Resolves and applies configured processing fees to the equipment being refined. */
public final class RefinementFeePolicy {
    private RefinementFeePolicy() { }

    /** Validates the fee definition and whether this exact equipment can pay it. */
    public static List<String> inspect(ItemStack equipment, JsonObject definition) {
        JsonElement feesElement = definition.get("fee");
        if (feesElement == null) return List.of();
        if (!feesElement.isJsonArray()) return List.of("fee 必须是数组");

        try {
            resolveCost(equipment, feesElement.getAsJsonArray());
        } catch (IllegalArgumentException | ArithmeticException exception) {
            return List.of(exception.getMessage());
        }
        if (!equipment.isDamageableItem() && hasPositiveValue(feesElement.getAsJsonArray())) {
            return List.of("配方要求扣除武器耐久，但该装备没有可用的原生耐久值");
        }
        return List.of();
    }

    /** Applies the fee to the disposable result stack after the outcome effects have been applied. */
    public static boolean apply(ItemStack equipment, JsonObject definition) {
        JsonElement feesElement = definition.get("fee");
        if (feesElement == null || feesElement.getAsJsonArray().isEmpty()) return false;
        long cost = resolveCost(equipment, feesElement.getAsJsonArray());
        if (cost <= 0) return false;

        long resultingDamage = (long) equipment.getDamageValue() + cost;
        if (resultingDamage >= equipment.getMaxDamage()) {
            equipment.shrink(equipment.getCount());
            return true;
        }
        equipment.setDamageValue((int) resultingDamage);
        return false;
    }

    private static long resolveCost(ItemStack equipment, JsonArray fees) {
        long total = 0;
        for (int index = 0; index < fees.size(); index++) {
            String location = "fee[" + index + "]";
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
