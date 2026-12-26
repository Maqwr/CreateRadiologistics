package com.radiologistics.create.ponder;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.node.SchemeExamples;
import com.radiologistics.create.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class RadiologisticsPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return Radiologistics.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(ModItems.RADIO_TRANSMITTER.getId(), "example", RadiologisticsPonderScenes::radioTransmitterScene);
        helper.addStoryBoard(ModItems.TRANSPARENT_SCREEN.getId(), "example", RadiologisticsPonderScenes::screenScene);
        helper.addStoryBoard(ModItems.PILOT_HELMET.getId(), "example", RadiologisticsPonderScenes::helmetScene);
        helper.addStoryBoard(ModItems.SERVO_MOTOR.getId(), "example", RadiologisticsPonderScenes::servoMotorScene);
        helper.addStoryBoard(ModItems.SMART_OPTICAL_SENSOR.getId(), "example", RadiologisticsPonderScenes::smartOpticalSensorScene);

        helper.forComponents(List.of(
                ModItems.MAIN_COMPUTER.getId(), ModItems.WIRE.getId(), ModItems.TUNING_FORK.getId(), ModItems.VACUUM_TUBE.getId(),
                ModItems.CABLE_MOUNT.getId(), ModItems.REDSTONE_LINK_MODULE.getId(), ModItems.MEMORY_MODULE.getId(),
                ModItems.GYROSCOPE_SENSOR.getId(), ModItems.ANTENNA.getId(), ModItems.JAMMER.getId(), ModItems.AUDIO_MODULE.getId(),
                ModItems.TRANSPARENT_SCREEN.getId(), ModItems.SERVO_MOTOR.getId(), ModItems.SMART_OPTICAL_SENSOR.getId(),
                ModItems.SERVO_BEARING.getId()))
            .addStoryBoard("example", RadiologisticsPonderScenes::networkScene);

        for (SchemeExamples.Example example : SchemeExamples.ALL) {
            List<ResourceLocation> components = new ArrayList<>();
            components.add(ModItems.MAIN_COMPUTER.getId());
            for (String module : example.modules()) {
                components.add(ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, module));
            }
            helper.forComponents(components).addStoryBoard(ExampleScenes.template(example.id()), ExampleScenes.SCENES.get(example.id()));
        }
    }
}
