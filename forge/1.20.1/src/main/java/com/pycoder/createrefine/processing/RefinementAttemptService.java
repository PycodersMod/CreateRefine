package com.pycoder.createrefine.processing;

import com.pycoder.createrefine.adapter.RefinementPreflight;
import com.pycoder.createrefine.config.ConfigSnapshot;
import com.pycoder.createrefine.config.ConfiguredRefinement;
import com.pycoder.createrefine.nbt.RefinementHistory;
import com.pycoder.createrefine.probability.RefinementOutcome;
import com.pycoder.createrefine.probability.RefinementOutcomePolicy;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** Pure decision boundary for processing integrations; it never charges or mutates the input stack. */
public final class RefinementAttemptService {
    private RefinementAttemptService() { }

    /**
     * Selects the highest-priority matching, supported recipe and rolls its outcome. All candidate
     * adapter checks complete before the random source is consumed.
     */
    public static Evaluation evaluate(ConfigSnapshot config, ItemStack input, RandomGenerator random) {
        return evaluateForRoute(config, input, random, null);
    }

    /** Evaluates only recipes that explicitly declare the requested single-step machine route. */
    public static Evaluation evaluateForRoute(ConfigSnapshot config, ItemStack input,
                                               RandomGenerator random, String adapterId) {
        if (config == null) return Evaluation.rejected(List.of("CR 配置快照为空"));
        if (input == null || input.isEmpty()) return Evaluation.rejected(List.of("输入装备为空"));
        if (random == null) return Evaluation.rejected(List.of("随机源为空"));

        ItemStack inputSnapshot = input.copy();
        List<RefinementPreflight.Candidate> candidates = config.preflightMatchingInput(inputSnapshot);
        if (candidates.isEmpty()) return Evaluation.rejected(List.of("没有标签匹配的 CR 配方"));

        ArrayList<String> rejectedCandidates = new ArrayList<>();
        boolean routeMatched = false;
        for (RefinementPreflight.Candidate candidate : candidates) {
            if (adapterId != null && !candidate.refinement().supportsSingleRoute(adapterId)) continue;
            routeMatched = true;
            if (!candidate.preflight().ready()) {
                candidate.preflight().issues().forEach(issue ->
                        rejectedCandidates.add(candidate.refinement().id() + ": " + issue));
                continue;
            }

            ConfiguredRefinement refinement = candidate.refinement();
            int misses = RefinementHistory.consecutiveMisses(inputSnapshot, refinement.id());
            var probability = refinement.probability();
            RefinementOutcome outcome = RefinementOutcomePolicy.roll(
                    probability.success(), probability.failure(), misses, probability.maxMisses(),
                    probability.criticalChance(), probability.destructionChance(), random);
            return new Evaluation(Optional.of(refinement), Optional.of(outcome), Optional.of(inputSnapshot),
                    misses, List.of());
        }
        return Evaluation.rejected(rejectedCandidates.isEmpty()
                ? List.of(routeMatched ? "没有可用的装备适配器" : "没有声明该加工设备路由的 CR 配方")
                : rejectedCandidates);
    }

    /** Call only after the machine has successfully committed the complete result and cost transaction. */
    public static int commitHistory(ItemStack survivingOutput, Evaluation evaluation) {
        if (evaluation == null || !evaluation.accepted() || survivingOutput == null || survivingOutput.isEmpty()) {
            return 0;
        }
        ConfiguredRefinement refinement = evaluation.refinement().orElseThrow();
        RefinementOutcome outcome = evaluation.outcome().orElseThrow();
        return RefinementHistory.commitAttemptResult(survivingOutput, refinement.id(), outcome,
                refinement.probability().maxMisses());
    }

    public record Evaluation(Optional<ConfiguredRefinement> refinement,
                             Optional<RefinementOutcome> outcome,
                             Optional<ItemStack> inputSnapshot,
                             int previousMisses,
                             List<String> issues) {
        public Evaluation {
            refinement = refinement == null ? Optional.empty() : refinement;
            outcome = outcome == null ? Optional.empty() : outcome;
            inputSnapshot = inputSnapshot == null ? Optional.empty() : inputSnapshot.map(ItemStack::copy);
            issues = List.copyOf(issues);
        }

        @Override
        public Optional<ItemStack> inputSnapshot() {
            return inputSnapshot.map(ItemStack::copy);
        }

        public boolean accepted() {
            return refinement.isPresent() && outcome.isPresent() && inputSnapshot.isPresent() && issues.isEmpty();
        }

        private static Evaluation rejected(List<String> issues) {
            return new Evaluation(Optional.empty(), Optional.empty(), Optional.empty(), 0, issues);
        }
    }
}
