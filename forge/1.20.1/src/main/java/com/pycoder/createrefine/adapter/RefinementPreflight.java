package com.pycoder.createrefine.adapter;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pycoder.createrefine.config.ConfiguredRefinement;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Validates every configured effect before a machine charges, rolls probability, or edits history. */
public final class RefinementPreflight {
    private static final Set<String> NUMERIC_ARRAYS = Set.of(
            "success_numeric", "failure_numeric", "critical_special_numeric");
    private static final Set<String> TRAIT_ARRAYS = Set.of(
            "success_traits", "failure_traits", "critical_special_traits");
    private static final Set<String> NUMERIC_MODES = Set.of("flat", "percent");
    private static final Set<String> DIRECTIONS = Set.of("raw", "beneficial", "harmful", "increase", "decrease");
    private static final Set<String> TRAIT_OPERATIONS = Set.of("add", "remove", "level_change", "set_state");
    private static final Set<String> TRAIT_SCOPES = Set.of("item", "module");

    private RefinementPreflight() { }

    public static Result inspect(ItemStack stack, JsonObject definition) {
        if (stack == null || stack.isEmpty()) return Result.rejected("输入装备为空");
        if (definition == null) return Result.rejected("配方定义为空");

        ArrayList<String> issues = new ArrayList<>();
        validateNonNegativeNumber(definition, "critical_numeric_multiplier", issues);
        validateNonNegativeNumber(definition, "critical_trait_multiplier", issues);
        validateDestruction(definition, issues);
        issues.addAll(RefinementFeePolicy.inspect(stack, definition));
        for (String key : NUMERIC_ARRAYS) inspectNumericArray(stack, definition, key, issues);
        for (String key : TRAIT_ARRAYS) inspectTraitArray(stack, definition, key, issues);
        return new Result(issues.isEmpty(), issues);
    }

    private static void inspectNumericArray(ItemStack stack, JsonObject definition, String key,
                                            List<String> issues) {
        JsonElement element = definition.get(key);
        if (element == null || !element.isJsonArray()) {
            issues.add(key + " 必须是数组");
            return;
        }
        for (int index = 0; index < element.getAsJsonArray().size(); index++) {
            JsonElement entry = element.getAsJsonArray().get(index);
            String location = key + "[" + index + "]";
            if (!entry.isJsonObject()) {
                issues.add(location + " 必须是对象");
                continue;
            }
            JsonObject effect = entry.getAsJsonObject();
            String stat = requiredString(effect, "stat", location, issues);
            String mode = requiredString(effect, "mode", location, issues);
            Double value = requiredFiniteNumber(effect, "value", location, issues);
            String direction = optionalString(effect, "direction", "raw", location, issues);
            if (mode != null && !NUMERIC_MODES.contains(mode)) issues.add(location + ".mode 不受支持: " + mode);
            if (!DIRECTIONS.contains(direction)) issues.add(location + ".direction 不受支持: " + direction);
            if (stat != null && value != null && mode != null && NUMERIC_MODES.contains(mode)
                    && DIRECTIONS.contains(direction) && !RefinementStatAdapters.supportsNumeric(stack, stat)) {
                issues.add(location + ": 没有装备适配器支持数值属性 " + stat);
            }
        }
    }

    private static void inspectTraitArray(ItemStack stack, JsonObject definition, String key,
                                          List<String> issues) {
        JsonElement element = definition.get(key);
        if (element == null || !element.isJsonArray()) {
            issues.add(key + " 必须是数组");
            return;
        }
        for (int index = 0; index < element.getAsJsonArray().size(); index++) {
            JsonElement entry = element.getAsJsonArray().get(index);
            String location = key + "[" + index + "]";
            if (!entry.isJsonObject()) {
                issues.add(location + " 必须是对象");
                continue;
            }
            JsonObject effect = entry.getAsJsonObject();
            String trait = requiredString(effect, "trait", location, issues);
            String operation = requiredString(effect, "operation", location, issues);
            String scope = optionalString(effect, "scope", "item", location, issues);
            if (operation != null && !TRAIT_OPERATIONS.contains(operation)) {
                issues.add(location + ".operation 不受支持: " + operation);
            }
            if (!TRAIT_SCOPES.contains(scope)) issues.add(location + ".scope 不受支持: " + scope);
            if ("level_change".equals(operation)) validateInteger(effect, "levels", location, issues);
            if (trait != null && operation != null && TRAIT_OPERATIONS.contains(operation)
                    && TRAIT_SCOPES.contains(scope)
                    && !RefinementStatAdapters.supportsTrait(stack, trait, operation, scope, effect)) {
                issues.add(location + ": 没有装备适配器支持特性 " + trait);
            }
        }
    }

    private static String requiredString(JsonObject object, String key, String location, List<String> issues) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()
                || element.getAsString().isBlank()) {
            issues.add(location + "." + key + " 必须是非空字符串");
            return null;
        }
        return element.getAsString();
    }

    private static String optionalString(JsonObject object, String key, String fallback,
                                         String location, List<String> issues) {
        JsonElement element = object.get(key);
        if (element == null) return fallback;
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()
                || element.getAsString().isBlank()) {
            issues.add(location + "." + key + " 必须是非空字符串");
            return fallback;
        }
        return element.getAsString();
    }

    private static Double requiredFiniteNumber(JsonObject object, String key, String location, List<String> issues) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            issues.add(location + "." + key + " 必须是数值");
            return null;
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value)) {
            issues.add(location + "." + key + " 必须是有限数值");
            return null;
        }
        return value;
    }

    private static void validateInteger(JsonObject object, String key, String location, List<String> issues) {
        Double value = requiredFiniteNumber(object, key, location, issues);
        if (value != null && (value != Math.rint(value) || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE)) {
            issues.add(location + "." + key + " 必须是有效整数");
        }
    }

    private static void validateNonNegativeNumber(JsonObject object, String key, List<String> issues) {
        Double value = requiredFiniteNumber(object, key, "配方", issues);
        if (value != null && value < 0.0) issues.add("配方." + key + " 不能为负数");
    }

    private static void validateDestruction(JsonObject definition, List<String> issues) {
        JsonElement element = definition.get("destruction");
        if (element == null || !element.isJsonObject()) {
            issues.add("destruction 必须是对象");
            return;
        }
        JsonElement type = element.getAsJsonObject().get("type");
        if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) {
            issues.add("destruction.type 必须是字符串");
        } else if (!"delete".equals(type.getAsString())) {
            issues.add("当前不支持 destruction.type=" + type.getAsString());
        }
    }

    public record Result(boolean ready, List<String> issues) {
        public Result {
            issues = List.copyOf(issues);
        }

        private static Result rejected(String issue) {
            return new Result(false, List.of(issue));
        }
    }

    public record Candidate(ConfiguredRefinement refinement, Result preflight) { }
}
