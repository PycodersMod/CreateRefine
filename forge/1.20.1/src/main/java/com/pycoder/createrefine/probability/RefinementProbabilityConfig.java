package com.pycoder.createrefine.probability;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pycoder.createprobabilitytuning.config.ProbabilityCurve;
import com.pycoder.createprobabilitytuning.probability.FormulaValidator;

/** CR-specific conditional chances layered on CPT's shared success/failure curves. */
public record RefinementProbabilityConfig(ProbabilityCurve success,
                                          ProbabilityCurve failure,
                                          double criticalChance,
                                          double destructionChance,
                                          int maxMisses) {
    public RefinementProbabilityConfig {
        validateChance(criticalChance, "c");
        validateChance(destructionChance, "d");
        if (maxMisses < 0) throw new IllegalArgumentException("max_n 不能为负数");
        validateFormula(success, "success_probability", maxMisses);
        validateFormula(failure, "failure_probability", maxMisses);
    }

    private static void validateFormula(ProbabilityCurve curve, String key, int maxN) {
        if (!curve.isContinuous()) return;
        FormulaValidator.Result result = new FormulaValidator().validate(curve.formula(), maxN);
        if (!result.valid()) {
            String reason = result.diagnostics().stream()
                    .map(diagnostic -> diagnostic.message())
                    .findFirst().orElse("无效公式");
            throw new IllegalArgumentException("probability." + key + ": " + reason);
        }
    }

    public static RefinementProbabilityConfig fromRecipe(JsonObject recipe) {
        JsonElement probabilityElement = recipe.get("probability");
        if (probabilityElement == null || !probabilityElement.isJsonObject()) {
            throw new IllegalArgumentException("缺少 probability 配置对象");
        }
        JsonObject probability = probabilityElement.getAsJsonObject();
        return new RefinementProbabilityConfig(
                ProbabilityConfigCodec.parseCurve(probability.get("success_probability")),
                ProbabilityConfigCodec.parseCurve(probability.get("failure_probability")),
                requiredNumber(probability, "c"),
                requiredNumber(probability, "d"),
                requiredInteger(probability, "max_n"));
    }

    private static double requiredNumber(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("probability." + key + " 必须是数值");
        }
        return value.getAsDouble();
    }

    private static int requiredInteger(JsonObject object, String key) {
        double value = requiredNumber(object, key);
        if (!Double.isFinite(value) || value != Math.rint(value)
                || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("probability." + key + " 必须是整数");
        }
        return (int) value;
    }

    private static void validateChance(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("probability." + name + " 必须在 [0,1] 内");
        }
    }
}
