package com.pycoder.createrefine.probability;

import java.util.Objects;
import java.util.random.RandomGenerator;

/** Resolves p first, then conditionally allocates 1-p through q. */
public final class RefinementOutcomePolicy {
    private RefinementOutcomePolicy() { }

    public static RefinementOutcome roll(ProbabilityCurve successProbability,
                                        ProbabilityCurve failureProbability,
                                        int consecutiveMisses, int maxMisses,
                                        double criticalSuccessChance,
                                        double destructionChance,
                                        RandomGenerator random) {
        Objects.requireNonNull(successProbability, "successProbability");
        Objects.requireNonNull(failureProbability, "failureProbability");
        Objects.requireNonNull(random, "random");
        validateConditionalChance(criticalSuccessChance, "criticalSuccessChance");
        validateConditionalChance(destructionChance, "destructionChance");
        if (maxMisses < 0) throw new IllegalArgumentException("maxMisses 不能为负数");

        double p = successProbability.atMisses(consecutiveMisses);
        if (random.nextDouble() < p) {
            return random.nextDouble() < criticalSuccessChance
                    ? RefinementOutcome.CRITICAL_SUCCESS : RefinementOutcome.SUCCESS;
        }

        double q = maxMisses > 0 && consecutiveMisses + 1 >= maxMisses
                ? 1.0 : failureProbability.atMisses(consecutiveMisses);
        if (random.nextDouble() >= q) return RefinementOutcome.MISS;
        return random.nextDouble() < destructionChance
                ? RefinementOutcome.DESTROYED : RefinementOutcome.DAMAGED;
    }

    private static void validateConditionalChance(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException(name + " 必须在 [0,1] 内");
        }
    }
}
