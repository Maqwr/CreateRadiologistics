package com.radiologistics.create;

import com.radiologistics.create.block.RadioTransmitterRenderer;
import com.radiologistics.create.block.GyroscopeSensorRenderer;
import com.radiologistics.create.registry.ModBlockEntities;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = Radiologistics.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientRegistrationHandler {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.RADIO_TRANSMITTER.get(), RadioTransmitterRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GYROSCOPE_SENSOR.get(), GyroscopeSensorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRANSPARENT_SCREEN.get(), com.radiologistics.create.block.ScreenBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SERVO_MOTOR.get(), com.radiologistics.create.block.ServoMotorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SMART_OPTICAL_SENSOR.get(), com.radiologistics.create.block.SmartOpticalSensorRenderer::new);
        com.radiologistics.create.compat.SimulatedClientCompat.registerRenderers(event);
    }

    @SubscribeEvent
    public static void registerItemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 1 ? 0xFF000000 | com.radiologistics.create.link.CableItems.colorOf(stack) : -1,
            com.radiologistics.create.registry.ModItems.WIRE.get());
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "block/radio_transmitter_click")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "block/gyroscope_sensor_gyro")));
        event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "block/servo_motor_horn")));
    }

    @SubscribeEvent
    public static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new com.radiologistics.create.ponder.RadiologisticsPonderPlugin());
        com.radiologistics.create.compat.VistaIntegrationHelper.disableVistaDebugLines();
        event.enqueueWork(() -> {
            com.radiologistics.create.compat.SimulatedClientCompat.setupFlywheel();
        });
    }
}
