package com.radiologistics.create.mixin;

import com.radiologistics.create.registry.ModCreativeModeTabs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {
    @Shadow
    private Collection<ItemStack> displayItems;

    @Inject(method = "buildContents", at = @At("TAIL"))
    private void radiologistics$reserveBannerRow(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
        if ((Object) this == ModCreativeModeTabs.MAIN_TAB.get()) {
            displayItems = ModCreativeModeTabs.withBannerRow(displayItems, ItemStack.EMPTY);
        }
    }
}
