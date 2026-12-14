package com.pycoder.createrefine.probability;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.pycoder.createprobabilitytuning.config.ProbabilityCurve;

import java.util.ArrayList;
import java.util.List;

/** Decodes CR's tuple syntax into CPT's shared probability curve implementation. */
public final class ProbabilityConfigCodec {
    private ProbabilityConfigCodec() { }

    public static ProbabilityCurve parseCurve(JsonElement element) {
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException("概率必须写成 [初始概率, 变化内容] 二元数组");
        }
        JsonArray tuple = element.getAsJsonArray();
        if (tuple.size() != 2 || !tuple.get(0).isJsonPrimitive()
                || !tuple.get(0).getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("概率二元数组第一项必须是初始浮点概率");
        }
        double initial = tuple.get(0).getAsDouble();
        JsonElement changes = tuple.get(1);
        if (changes.isJsonArray()) {
            List<Double> increments = new ArrayList<>();
            for (JsonElement increment : changes.getAsJsonArray()) {
                if (!increment.isJsonPrimitive() || !increment.getAsJsonPrimitive().isNumber()) {
                    throw new IllegalArgumentException("离散概率变化数组只能包含数值");
                }
                increments.add(increment.getAsDouble());
            }
            return new ProbabilityCurve(initial, increments, "");
        }
        if (changes.isJsonPrimitive()) {
            JsonPrimitive primitive = changes.getAsJsonPrimitive();
            if (primitive.isString()) return new ProbabilityCurve(initial, List.of(), primitive.getAsString());
        }
        throw new IllegalArgumentException("概率变化内容必须是函数表达式字符串或数值数组");
    }
}
