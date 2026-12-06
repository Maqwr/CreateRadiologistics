package com.radiologistics.create.mixin;

import com.radiologistics.create.registry.ModBlocks;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.util.assembly.SimAssemblyContraption;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SimAssemblyContraption.class, remap = false)
public class SimAssemblyContraptionMixin {

    @Redirect(
        method = "moveBlock",
        at = @At(
            value = "INVOKE",
            target = "Lcom/tterrag/registrate/util/entry/BlockEntry;has(Lnet/minecraft/world/level/block/state/BlockState;)Z"
        ),
        remap = false
    )
    private boolean radiologistics$includeServoBearing(BlockEntry<?> instance, BlockState state) {
        if (instance == SimBlocks.SWIVEL_BEARING) {
            return instance.has(state) || state.is(ModBlocks.SERVO_BEARING.get());
        }
        return instance.has(state);
    }
}
