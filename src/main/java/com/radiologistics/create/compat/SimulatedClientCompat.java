package com.radiologistics.create.compat;

import com.radiologistics.create.registry.ModBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class SimulatedClientCompat {

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (!SimulatedCompat.isLoaded()) return;
        Impl.registerRenderers(event);
    }

    public static void setupFlywheel() {
        if (!SimulatedCompat.isLoaded()) return;
        Impl.setupFlywheel();
    }

    @SuppressWarnings("unchecked")
    private static class Impl {
        static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            try {
                event.registerBlockEntityRenderer(
                    (BlockEntityType) ModBlockEntities.SERVO_BEARING.get(),
                    com.radiologistics.create.block.ServoBearingRenderer::new
                );
                event.registerBlockEntityRenderer(
                    (BlockEntityType) ModBlockEntities.SERVO_BEARING_PLATE.get(),
                    dev.simulated_team.simulated.content.blocks.swivel_bearing.link_block.SwivelBearingPlateBlockRenderer::new
                );
            } catch (Throwable t) {
                com.radiologistics.create.Radiologistics.LOGGER.error("Failed to register Simulated client renderers", t);
            }
        }

        static void setupFlywheel() {
            try {
                dev.engine_room.flywheel.api.visualization.VisualizerRegistry.setVisualizer(
                    (BlockEntityType) ModBlockEntities.SERVO_BEARING.get(),
                    new dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer<>(
                        com.radiologistics.create.block.ServoBearingVisual::new,
                        be -> false
                    )
                );
            } catch (Throwable ignored) {}
        }
    }
}
