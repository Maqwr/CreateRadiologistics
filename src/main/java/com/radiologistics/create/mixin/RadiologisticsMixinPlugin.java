package com.radiologistics.create.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class RadiologisticsMixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("SwivelBearingBlockEntityMixin")
                || mixinClassName.endsWith("SwivelBearingPlateBlockEntityMixin")
                || mixinClassName.endsWith("SimAssemblyContraptionMixin")) {
            return isModPresent("simulated", targetClassName);
        }
        if (mixinClassName.endsWith("SubLevelAssemblyHelperMixin")) {
            return isModPresent("sable", targetClassName);
        }
        if (mixinClassName.endsWith("WeaponFiringControlMixin")
                || mixinClassName.endsWith("NetworkFiltererBlockEntityMixin")) {
            return isModPresent("create_radar", targetClassName);
        }
        if (mixinClassName.endsWith("ClientConfigsMixin")) {
            return isModPresent("vista", targetClassName);
        }
        if (mixinClassName.endsWith("ToolgunBlueprintCompatMixin")) {
            return isModPresent("create_aeronautics_toolgun", targetClassName);
        }
        return true;
    }

    private boolean isModPresent(String modId, String targetClassName) {
        try {
            Class<?> loadingModListClass = Class.forName("net.neoforged.fml.loading.LoadingModList");
            Object loadingModList = loadingModListClass.getMethod("get").invoke(null);
            if (loadingModList != null) {
                Object modFile = loadingModListClass.getMethod("getModFileById", String.class).invoke(loadingModList, modId);
                if (modFile != null) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> modListClass = Class.forName("net.neoforged.fml.ModList");
            Object modList = modListClass.getMethod("get").invoke(null);
            if (modList != null) {
                Boolean loaded = (Boolean) modListClass.getMethod("isLoaded", String.class).invoke(modList, modId);
                if (loaded != null && loaded) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}

        try {
            String resourcePath = targetClassName.replace('.', '/') + ".class";
            if (getClass().getClassLoader().getResource(resourcePath) != null) {
                return true;
            }
        } catch (Throwable ignored) {}

        return false;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
