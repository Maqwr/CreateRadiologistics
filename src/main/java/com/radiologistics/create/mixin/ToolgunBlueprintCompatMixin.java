package com.radiologistics.create.mixin;

import com.radiologistics.create.compat.ToolgunBlueprintCompat;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.enxv.aeronauticsstructuretool.blueprint.compat.BlockEntityCompatibilityPipeline", remap = false)
public abstract class ToolgunBlueprintCompatMixin {

    @ModifyVariable(method = "remapForSave", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0, remap = false)
    private static CompoundTag radiologistics$disguiseBeforeSave(CompoundTag plot) {
        return ToolgunBlueprintCompat.disguise(plot);
    }

    @ModifyVariable(method = "remapForSave", at = @At("RETURN"), argsOnly = true, ordinal = 0, require = 0, remap = false)
    private static CompoundTag radiologistics$restoreAfterSave(CompoundTag plot) {
        return ToolgunBlueprintCompat.restore(plot);
    }

    @ModifyVariable(method = "remapForLoad", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0, remap = false)
    private static CompoundTag radiologistics$disguiseBeforeLoad(CompoundTag plot) {
        return ToolgunBlueprintCompat.disguise(plot);
    }

    @ModifyVariable(method = "remapForLoad", at = @At("RETURN"), argsOnly = true, ordinal = 0, require = 0, remap = false)
    private static CompoundTag radiologistics$restoreAfterLoad(CompoundTag plot) {
        return ToolgunBlueprintCompat.restore(plot);
    }

    @Redirect(method = "refreshAfterLoad", at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"), require = 0, remap = false)
    private static boolean radiologistics$matchServoBearingPlate(String actual, Object expected) {
        return ToolgunBlueprintCompat.idEquals(actual, expected);
    }
}
