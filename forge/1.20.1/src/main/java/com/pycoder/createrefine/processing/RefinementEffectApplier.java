package com.pycoder.createrefine.processing;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pycoder.createprobabilitytuning.api.FailureAction;
import com.pycoder.createprobabilitytuning.api.FailureContext;
import com.pycoder.createprobabilitytuning.api.FailureHandlers;
import com.pycoder.createprobabilitytuning.api.FailureResult;
import com.pycoder.createrefine.adapter.RefinementFeePolicy;
import com.pycoder.createrefine.adapter.RefinementPreflight;
import com.pycoder.createrefine.adapter.RefinementStatAdapters;
import com.pycoder.createrefine.config.ConfiguredRefinement;
import com.pycoder.createrefine.probability.RefinementOutcome;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** Applies a rolled result to a copy so a failed adapter cannot partially mutate machine input. */
public final class RefinementEffectApplier {
    private RefinementEffectApplier() { }

    public static Result apply(ItemStack source, RefinementAttemptService.Evaluation evaluation) {
        return apply(source, evaluation, null, null, "unknown");
    }

    public static Result apply(ItemStack source, RefinementAttemptService.Evaluation evaluation,
                               Level level, BlockPos position, String machineType) {
        if (source == null || source.isEmpty()) return Result.rejected("输入装备为空");
        if (evaluation == null || !evaluation.accepted()) return Result.rejected("加工决策未通过预检");

        ConfiguredRefinement refinement = evaluation.refinement().orElseThrow();
        ItemStack evaluatedInput = evaluation.inputSnapshot().orElseThrow();
        if (!ItemStack.matches(source, evaluatedInput)) {
            return Result.rejected("加工输入在概率判定后发生变化，必须重新预检和抽取概率");
        }
        if (!refinement.matchesInput(source)) return Result.rejected("加工输入已不再匹配配方标签");
        if (!RefinementPreflight.inspect(source, refinement.definition()).ready()) {
            return Result.rejected("装备适配器预检状态已变化");
        }

        RefinementOutcome outcome = evaluation.outcome().orElseThrow();
        if (outcome == RefinementOutcome.FAILURE) {
            return dispatchFailure(source, evaluation, refinement, level, position, machineType);
        }
        if (outcome == RefinementOutcome.DESTROYED) return Result.destroyed(outcome);

        ItemStack workingCopy = evaluatedInput.copyWithCount(1);
        JsonObject definition = refinement.definition();
        try {
            switch (outcome) {
                case SUCCESS -> applySet(workingCopy, definition, "success_numeric", "success_traits", 1.0);
                case CRITICAL_SUCCESS -> {
                    double numericMultiplier = number(definition, "critical_numeric_multiplier");
                    double traitMultiplier = number(definition, "critical_trait_multiplier");
                    applySet(workingCopy, definition, "success_numeric", "success_traits",
                            numericMultiplier, traitMultiplier);
                    applySet(workingCopy, definition, "critical_special_numeric",
                            "critical_special_traits", 1.0);
                }
                case DAMAGED -> applySet(workingCopy, definition, "failure_numeric", "failure_traits", 1.0);
                case MISS -> { }
                case FAILURE, DESTROYED -> throw new IllegalStateException("terminal failure must use CPT dispatch");
            }
            RefinementFeePolicy.apply(workingCopy, definition);
        } catch (RuntimeException exception) {
            return Result.rejected("加工结果应用失败: " + exception.getMessage());
        }
        return workingCopy.isEmpty() ? Result.destroyed(outcome) : Result.applied(workingCopy, outcome);
    }

    private static Result dispatchFailure(ItemStack source, RefinementAttemptService.Evaluation evaluation,
                                          ConfiguredRefinement refinement, Level level,
                                          BlockPos position, String machineType) {
        int nextAttempt = evaluation.previousMisses() == Integer.MAX_VALUE
                ? Integer.MAX_VALUE : evaluation.previousMisses() + 1;
        FailureContext context = new FailureContext(refinement.id(), source, nextAttempt,
                machineType, level, position);
        Optional<FailureResult> dispatched = FailureHandlers.dispatch(
                refinement.id(), refinement.failureHandlerId(), context);
        FailureResult result = dispatched.orElseGet(FailureResult::consume);
        return switch (result.action()) {
            case CONSUME -> Result.destroyed(RefinementOutcome.FAILURE);
            case RETAIN, REPLACE -> {
                ItemStack replacement = result.input();
                yield replacement.isEmpty()
                        ? Result.destroyed(RefinementOutcome.FAILURE)
                        : Result.applied(replacement, RefinementOutcome.FAILURE);
            }
        };
    }

    private static void applySet(ItemStack workingCopy, JsonObject definition,
                                 String numericKey, String traitKey, double multiplier) {
        applySet(workingCopy, definition, numericKey, traitKey, multiplier, multiplier);
    }

    private static void applySet(ItemStack workingCopy, JsonObject definition,
                                 String numericKey, String traitKey,
                                 double numericMultiplier, double traitMultiplier) {
        applyArray(workingCopy, definition.getAsJsonArray(numericKey), true, numericMultiplier);
        applyArray(workingCopy, definition.getAsJsonArray(traitKey), false, traitMultiplier);
    }

    private static void applyArray(ItemStack workingCopy, JsonArray effects, boolean numeric, double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier < 0.0) {
            throw new IllegalArgumentException("效果倍率必须是非负有限数值");
        }
        for (JsonElement entry : effects) {
            JsonObject effect = entry.getAsJsonObject();
            if (numeric) RefinementStatAdapters.applyNumeric(workingCopy, effect, multiplier);
            else RefinementStatAdapters.applyTrait(workingCopy, effect, multiplier);
        }
    }

    private static double number(JsonObject definition, String key) {
        double value = definition.get(key).getAsDouble();
        if (!Double.isFinite(value) || value < 0.0) throw new IllegalArgumentException(key + " 无效");
        return value;
    }

    public record Result(boolean ready, Optional<ItemStack> output,
                         Optional<RefinementOutcome> outcome, String issue) {
        public Result {
            output = output == null ? Optional.empty() : output.map(ItemStack::copy);
            outcome = outcome == null ? Optional.empty() : outcome;
            issue = issue == null ? "" : issue;
        }

        @Override
        public Optional<ItemStack> output() {
            return output.map(ItemStack::copy);
        }

        private static Result applied(ItemStack output, RefinementOutcome outcome) {
            return new Result(true, Optional.of(output), Optional.of(outcome), "");
        }

        private static Result destroyed(RefinementOutcome outcome) {
            return new Result(true, Optional.empty(), Optional.of(outcome), "");
        }

        private static Result rejected(String issue) {
            return new Result(false, Optional.empty(), Optional.empty(), issue);
        }
    }
}
