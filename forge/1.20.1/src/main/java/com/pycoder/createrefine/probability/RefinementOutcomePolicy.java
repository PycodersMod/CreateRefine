package com.pycoder.createrefine.probability;

import com.pycoder.createprobabilitytuning.config.ProbabilityCurve;

import java.util.Objects;
import java.util.random.RandomGenerator;

/** Uses CPT's curve evaluator for p/q, then applies CR's critical-success split. */
public final class RefinementOutcomePolicy {
    private RefinementOutcomePolicy() { }

    public static RefinementOutcome roll(ProbabilityCurve successProbability,
                                        ProbabilityCurve failureProbability,
                                        int consecutiveMisses, int maxMisses,
                                        double criticalSuccessChance,
                                        RandomGenerator random) {
        Objects.requireNonNull(successProbability, "successProbability");
        Objects.requireNonNull(failureProbability, "failureProbability");
        Objects.requireNonNull(random, "random");
        validateConditionalChance(criticalSuccessChance, "criticalSuccessChance");
        if (consecutiveMisses < 0) throw new IllegalArgumentException("连续未成功次数不能为负数");
        if (maxMisses < 0) throw new IllegalArgumentException("max_n 不能为负数");

        double p = clamp(successProbability.calculate(consecutiveMisses));
        if (random.nextDouble() < p) {
            return random.nextDouble() < criticalSuccessChance
                    ? RefinementOutcome.CRITICAL_SUCCESS : RefinementOutcome.SUCCESS;
        }

        double q = maxMisses > 0 && (long) consecutiveMisses + 1 >= maxMisses
                ? 1.0 : clamp(failureProbability.calculate(consecutiveMisses));
        return random.nextDouble() < q ? RefinementOutcome.FAILURE : RefinementOutcome.MISS;
    }

    private static double clamp(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("概率曲线结果必须是有限数值");
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static void validateConditionalChance(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException(name + " 必须在 [0,1] 内");
        }
    }
}
