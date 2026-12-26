package com.radiologistics.create.mixin;

import com.radiologistics.create.ponder.PonderTranslucency;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.foundation.PonderScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PonderScene.class, remap = false)
public abstract class PonderSceneRenderMixin {
    @ModifyVariable(method = "renderScene", at = @At("HEAD"), argsOnly = true)
    private SuperRenderTypeBuffer radiologistics$mainTargetTranslucency(SuperRenderTypeBuffer buffer) {
        return PonderTranslucency.wrap(buffer);
    }

    @Inject(method = "renderScene", at = @At("RETURN"))
    private void radiologistics$drawTranslucency(CallbackInfo ci) {
        PonderTranslucency.flush();
    }
}
