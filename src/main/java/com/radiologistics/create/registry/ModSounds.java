package com.radiologistics.create.registry;

import com.radiologistics.create.Radiologistics;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Radiologistics.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> PORT_HOVER = register("port_hover");
    public static final DeferredHolder<SoundEvent, SoundEvent> FORK_RING = register("fork_ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> LINK_CANCEL = register("link_cancel");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_LINK = register("radio_link");
    public static final DeferredHolder<SoundEvent, SoundEvent> RADIO_UNLINK = register("radio_unlink");
    public static final DeferredHolder<SoundEvent, SoundEvent> TUBE_INSERT = register("tube_insert");
    public static final DeferredHolder<SoundEvent, SoundEvent> TUBE_REMOVE = register("tube_remove");
    public static final DeferredHolder<SoundEvent, SoundEvent> CABLE_GRAB = register("cable_grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> CABLE_PLUG = register("cable_plug");
    public static final DeferredHolder<SoundEvent, SoundEvent> CABLE_UNPLUG = register("cable_unplug");
    public static final DeferredHolder<SoundEvent, SoundEvent> CABLE_CUT = register("cable_cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> CABLE_CANCEL = register("cable_cancel");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUNT_HOOK = register("mount_hook");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUNT_UNHOOK = register("mount_unhook");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, name)));
    }
}
