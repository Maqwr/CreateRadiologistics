package com.radiologistics.create.mixin;

import com.radiologistics.create.block.ServoBearingBlockEntity;
import com.radiologistics.create.registry.ModBlocks;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity;
import dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockEntity;
import dev.simulated_team.simulated.index.SimBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SwivelBearingBlockEntity.class, remap = false)
public abstract class SwivelBearingBlockEntityMixin {

    @Redirect(
        method = "assemble",
        at = @At(
            value = "INVOKE",
            target = "Lcom/tterrag/registrate/util/entry/BlockEntry;getDefaultState()Lnet/minecraft/world/level/block/state/BlockState;"
        ),
        remap = false
    )
    private BlockState radiologistics(BlockEntry<?> instance) {
        if ((Object) this instanceof ServoBearingBlockEntity) {
            return ModBlocks.SERVO_BEARING_PLATE.get().defaultBlockState();
        }
        return instance.getDefaultState();
    }

    @Redirect(
        method = {
            "tick",
            "attachConstraints",
            "reattachConstraint",
            "checkPersistence",
            "associatePlateWithParent",
            "setTargetAngleFromCurrentOrientation",
            "destroyPlate"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/core/Holder;)Z"
        ),
        remap = false
    )
    private boolean radiologistics(BlockState state, Holder<?> holder) {
        if (state.is(ModBlocks.SERVO_BEARING_PLATE.get())) {
            return true;
        }
        return state.is((Holder<Block>) holder);
    }

    @org.spongepowered.asm.mixin.Shadow
    private boolean assembling;

    @Inject(method = "destroyPlate", at = @At("HEAD"), cancellable = true, remap = false)
    private void radiologistics(CallbackInfo ci) {
        if (this.assembling) {
            ci.cancel();
            return;
        }
        if ((Object) this instanceof ServoBearingBlockEntity servo) {
            BlockPos platePos = servo.getPlatePos();
            if (platePos != null && servo.getLevel() != null && !servo.getLevel().isClientSide()) {
                Level level = servo.getLevel();
                BlockState state = level.getBlockState(platePos);
                if (state.is(ModBlocks.SERVO_BEARING_PLATE.get()) || state.is(SimBlocks.SWIVEL_BEARING_LINK_BLOCK.get())) {
                    BlockEntity be = level.getBlockEntity(platePos);
                    if (be instanceof SwivelBearingPlateBlockEntity plateBe) {
                        plateBe.beforeAssembly();
                    }
                    level.setBlock(platePos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            ci.cancel();
        }
    }
}
