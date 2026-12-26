package com.radiologistics.create.registry;

import com.radiologistics.create.Radiologistics;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Radiologistics.MODID);

    public static final int BANNER_ROW_WIDTH = 9;

    public static <T> List<T> withBannerRow(Collection<T> items, T empty) {
        List<T> result = new ArrayList<>(items.size() + BANNER_ROW_WIDTH);
        for (int i = 0; i < BANNER_ROW_WIDTH; i++) {
            result.add(empty);
        }
        result.addAll(items);
        return result;
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
        CREATIVE_MODE_TABS.register("radiologistics_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.radiologistics_tab"))
            .hideTitle()
            .icon(() -> ModItems.MAIN_COMPUTER.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.MAIN_COMPUTER.get());
                output.accept(ModItems.RADIO_TRANSMITTER.get());
                output.accept(ModItems.REDSTONE_LINK_MODULE.get());
                output.accept(ModItems.MEMORY_MODULE.get());
                output.accept(ModItems.GYROSCOPE_SENSOR.get());
                output.accept(ModItems.ANTENNA.get());
                output.accept(ModItems.JAMMER.get());
                output.accept(ModItems.AUDIO_MODULE.get());
                output.accept(ModItems.TRANSPARENT_SCREEN.get());
                output.accept(ModItems.PILOT_HELMET.get());
                output.accept(ModItems.WIRE.get());
                output.accept(ModItems.CABLE_MOUNT.get());
                output.accept(ModItems.TUNING_FORK.get());
                output.accept(ModItems.SERVO_MOTOR.get());
                output.accept(ModItems.SERVO_BEARING.get());
                output.accept(ModItems.SMART_OPTICAL_SENSOR.get());

                if (net.neoforged.fml.ModList.get().isLoaded("createbigcannons")) {
                    output.accept(ModItems.WIRED_INERTIA_FUZE.get());
                }

                output.accept(ModItems.SIGNAL_ALLOY.get());
                output.accept(ModItems.SIGNAL_ALLOY_SHEET.get());
                output.accept(ModItems.CIRCUIT_BOARD.get());
                output.accept(ModItems.VACUUM_TUBE.get());
                output.accept(ModItems.QUARTZ_RESONATOR.get());
                output.accept(ModItems.SERVO_ACTUATOR.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VISTA_TAB =
        CREATIVE_MODE_TABS.register("vista_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.vista_tab"))
            .icon(() -> {
                net.minecraft.world.item.Item hollow = net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("vista", "hollow_cassette"));
                return (hollow != net.minecraft.world.item.Items.AIR ? hollow : ModItems.MAIN_COMPUTER.get()).getDefaultInstance();
            })
            .displayItems((parameters, output) -> {
                try {
                    for (net.minecraft.world.item.Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                        net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
                        if (id.getNamespace().equals("vista")) {
                            output.accept(item);
                        }
                    }
                } catch (Exception ignored) {}
            })
            .build());
}
