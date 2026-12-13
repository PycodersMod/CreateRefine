package com.pycoder.createrefine.probability;

@FunctionalInterface
public interface ProbabilityCalculator {
    double calculate(double initial, int failures);
}
