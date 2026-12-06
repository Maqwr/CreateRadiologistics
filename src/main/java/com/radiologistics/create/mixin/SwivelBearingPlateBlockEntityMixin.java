package com.radiologistics.create.mixin;

import dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockEntity;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SwivelBearingPlateBlockEntity.class, remap = false)
public class SwivelBearingPlateBlockEntityMixin {

    @Shadow
    private BlockPos parent;

    @Inject(method = "destroyBearing", at = @At("HEAD"), remap = false)
    private void radiologistics$destroyServoBearing(CallbackInfo ci) {
        SwivelBearingPlateBlockEntity self = (SwivelBearingPlateBlockEntity) (Object) this;
        if (this.parent != null && self.getLevel() != null && !self.getLevel().isClientSide()) {
            if (self.getLevel().getBlockState(this.parent).is(com.radiologistics.create.registry.ModBlocks.SERVO_BEARING.get())) {
                self.getLevel().destroyBlock(this.parent, false);
            }
        }
    }
}
