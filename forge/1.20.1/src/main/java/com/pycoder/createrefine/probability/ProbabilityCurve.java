package com.pycoder.createrefine.probability;

import java.util.List;

/** A probability tuple: initial probability and per-attempt increments. */
public record ProbabilityCurve(double initial, List<Double> changes, String formula) {
    public ProbabilityCurve {
        changes = changes == null ? List.of() : List.copyOf(changes);
        formula = formula == null ? "" : formula.trim();
        if (!Double.isFinite(initial) || initial < 0.0 || initial > 1.0) {
            throw new IllegalArgumentException("初始概率必须是 [0,1] 内的有限浮点数");
        }
        if (!formula.isEmpty() && !changes.isEmpty()) {
            throw new IllegalArgumentException("变化内容只能是函数表达式或离散数组，不能同时指定");
        }
        if (changes.stream().anyMatch(value -> value == null || !Double.isFinite(value))) {
            throw new IllegalArgumentException("概率变化数组必须只包含有限数值");
        }
        if (!formula.isEmpty()) {
            FormulaExpression.parse(formula);
        }
    }

    public double atMisses(int misses) {
        if (misses < 0) throw new IllegalArgumentException("连续未成功次数不能为负数");
        double value = initial;
        if (!formula.isEmpty()) {
            FormulaExpression expression = FormulaExpression.parse(formula);
            for (int n = 1; n <= misses; n++) value += expression.evaluate(n);
        } else {
            for (int n = 0; n < misses; n++) value += changes.get(Math.min(n, changes.size() - 1));
        }
        if (!Double.isFinite(value)) throw new IllegalArgumentException("概率曲线计算结果不是有限数值");
        return Math.max(0.0, Math.min(1.0, value));
    }
}
