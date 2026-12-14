package com.pycoder.createrefine.mixin;

import com.pycoder.createrefine.CreateRefine;
import com.pycoder.createrefine.processing.RefinementAttemptService;
import com.pycoder.createrefine.processing.RefinementEffectApplier;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.minecraft.core.BlockPos;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Routes configured single-step CR press refinements through Create's normal press cycle. */
@Mixin(MechanicalPressBlockEntity.class)
public abstract class MechanicalPressRefinementMixin {
    @Unique
    private static final String CR$PRESS_ADAPTER = "create:mechanical_press";

    @Inject(method = "tryProcessInWorld", at = @At("HEAD"), cancellable = true)
    private void cr$processWorldItem(ItemEntity itemEntity, boolean simulate,
                                     CallbackInfoReturnable<Boolean> callback) {
        ItemStack input = itemEntity.getItem();
        if (!cr$canHandle(input)) return;
        if (simulate) {
            callback.setReturnValue(true);
            return;
        }

        MechanicalPressBlockEntity press = (MechanicalPressBlockEntity) (Object) this;
        Level level = press.getLevel();
        if (level == null || level.isClientSide) return;
        int count = press.canProcessInBulk() ? input.getCount() : 1;
        List<ItemStack> outputs = cr$processItems(level, press.getBlockPos(), input, count);
        if (outputs == null) return;

        press.getPressingBehaviour().particleItems.add(input.copyWithCount(1));
        if (count >= input.getCount()) {
            itemEntity.discard();
        } else {
            input.shrink(count);
        }
        for (ItemStack output : outputs) {
            ItemEntity created = new ItemEntity(level, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), output);
            created.setDefaultPickUpDelay();
            created.setDeltaMovement(VecHelper.offsetRandomly(Vec3.ZERO, level.random, .05f));
            level.addFreshEntity(created);
            press.onItemPressed(output);
        }
        callback.setReturnValue(true);
    }

    @Inject(method = "tryProcessOnBelt", at = @At("HEAD"), cancellable = true)
    private void cr$processBeltItem(TransportedItemStack transported, List<ItemStack> outputList,
                                    boolean simulate, CallbackInfoReturnable<Boolean> callback) {
        if (transported == null || !cr$canHandle(transported.stack)) return;
        if (simulate) {
            callback.setReturnValue(true);
            return;
        }
        if (outputList == null) return;

        MechanicalPressBlockEntity press = (MechanicalPressBlockEntity) (Object) this;
        Level level = press.getLevel();
        if (level == null || level.isClientSide) return;
        int count = press.canProcessInBulk() ? transported.stack.getCount() : 1;
        List<ItemStack> outputs = cr$processItems(level, press.getBlockPos(), transported.stack, count);
        if (outputs == null) return;

        outputList.addAll(outputs);
        for (ItemStack output : outputs) press.onItemPressed(output);
        press.getPressingBehaviour().particleItems.add(transported.stack.copyWithCount(1));
        callback.setReturnValue(true);
    }

    @Unique
    private static boolean cr$canHandle(ItemStack input) {
        if (input == null || input.isEmpty()) return false;
        return CreateRefine.config().preflightMatchingInput(input).stream()
                .anyMatch(candidate -> candidate.preflight().ready()
                        && candidate.refinement().supportsSingleRoute(CR$PRESS_ADAPTER));
    }

    /** Returns null when current state no longer passes preflight; no real input stack is changed. */
    @Unique
    private static List<ItemStack> cr$processItems(Level level, BlockPos position, ItemStack input, int count) {
        if (count <= 0 || !cr$canHandle(input)) return null;
        RandomGenerator random = new RandomGenerator() {
            @Override
            public long nextLong() {
                return level.random.nextLong();
            }
        };
        ArrayList<ItemStack> outputs = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            ItemStack singleInput = ItemHandlerHelper.copyStackWithSize(input, 1);
            RefinementAttemptService.Evaluation evaluation = RefinementAttemptService.evaluateForRoute(
                    CreateRefine.config(), singleInput, random, CR$PRESS_ADAPTER);
            if (!evaluation.accepted()) return null;

            RefinementEffectApplier.Result applied = RefinementEffectApplier.apply(singleInput, evaluation, level, position, CR$PRESS_ADAPTER);
            if (!applied.ready()) return null;
            ItemStack output = applied.output().orElse(ItemStack.EMPTY);
            if (!output.isEmpty()) {
                RefinementAttemptService.commitHistory(output, evaluation);
                outputs.add(output);
            }
        }
        return outputs;
    }
}
