package com.radiologistics.create.link;

import com.radiologistics.create.block.AntennaBlock;
import com.radiologistics.create.block.BaseModuleBlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.SmartOpticalSensorBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class ModuleLinker {
    private static final String CANNON_MOUNT_CLASS = "rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity";
    private static final String VIEW_FINDER_CLASS = "net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity";

    private ModuleLinker() {}

    private static void message(@Nullable Player player, Component text) {
        if (player != null) {
            player.displayClientMessage(text, true);
        }
    }

    private static boolean isInstance(String className, Object object) {
        if (object == null) {
            return false;
        }
        try {
            return Class.forName(className).isInstance(object);
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean isComputer(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MainComputerBlockEntity;
    }

    public static boolean isDisplayBoard(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof FlapDisplayBlockEntity || be instanceof NixieTubeBlockEntity;
    }

    public static boolean isLinkTarget(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null || be instanceof MainComputerBlockEntity) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (AntennaBlock.isAntenna(state) && AntennaBlock.parentOf(level, pos, state) != null) {
            return false;
        }
        if (ScreenGroups.isScreen(state) && !ScreenGroups.isMain(state)) {
            return false;
        }
        return be instanceof BaseModuleBlockEntity
            || be instanceof SmartOpticalSensorBlockEntity
            || be instanceof com.radiologistics.create.block.ServoMotorBlockEntity
            || be instanceof com.radiologistics.create.block.IServoBearing
            || be instanceof FlapDisplayBlockEntity
            || be instanceof NixieTubeBlockEntity
            || be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity
            || isInstance(CANNON_MOUNT_CLASS, be)
            || isInstance(VIEW_FINDER_CLASS, be)
            || isNetworkFilterer(level, pos);
    }

    public static boolean isLinked(Level level, MainComputerBlockEntity computer, BlockPos pos) {
        if (isDisplayBoard(level, pos)) {
            return computer.isDisplayBoardLinked(pos);
        }
        return computer.isModuleLinked(pos);
    }

    public static boolean connect(Level level, MainComputerBlockEntity computer, BlockPos pos, ModuleLink link, @Nullable Player player) {
        if (isLinked(level, computer, pos)) {
            return false;
        }
        toggle(level, computer, pos, player);
        if (!isLinked(level, computer, pos)) {
            return false;
        }
        computer.setPhysicalLink(pos, link);
        return true;
    }

    @Nullable
    public static ModuleLink disconnect(Level level, MainComputerBlockEntity computer, BlockPos pos, @Nullable Player player) {
        if (!isLinked(level, computer, pos)) {
            return null;
        }
        ModuleLink link = computer.getPhysicalLink(pos);
        computer.removePhysicalLink(pos);
        toggle(level, computer, pos, player);
        return link;
    }

    public static void toggle(Level level, MainComputerBlockEntity computer, BlockPos targetPos, @Nullable Player player) {
        BlockEntity targetBe = level.getBlockEntity(targetPos);
        boolean isCannonMount = false;
        try {
            Class<?> cmClass = Class.forName("rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity");
            if (cmClass.isInstance(targetBe)) {
                isCannonMount = true;
            }
        } catch (ClassNotFoundException ignored) {}

        boolean isCamera = false;
        try {
            Class<?> vfClass = Class.forName("net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity");
            if (vfClass.isInstance(targetBe)) {
                isCamera = true;
            }
        } catch (ClassNotFoundException ignored) {}

        boolean isNetworkController = isNetworkFilterer(level, targetPos);

        if (targetBe instanceof BaseModuleBlockEntity module) {
            net.minecraft.world.level.block.state.BlockState mState = level.getBlockState(targetPos);
            if (mState.getBlock() instanceof com.radiologistics.create.block.BaseModuleBlock moduleBlock) {
                String type = moduleBlock.getModuleType();
                if (computer.getBlockPos().equals(module.getComputerPos())) {
                    if (type.equals("jammer") || type.equals("gyroscope") || type.equals("screen")) {
                        computer.unlinkModule(type, targetPos);
                    } else {
                        computer.unlinkModule(type);
                    }
                    module.setComputerPos(null);
                    if (module instanceof com.radiologistics.create.block.ScreenBlockEntity screen) {
                        screen.setGizmosJson("[]");
                    }
                    module.setChanged();
                    level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                    message(player, Component.literal("Module disconnected"));
                } else {
                    if (module.getComputerPos() != null) {
                        BlockEntity prevCompBe = level.getBlockEntity(module.getComputerPos());
                        if (prevCompBe instanceof MainComputerBlockEntity prevComputer) {
                            if (type.equals("jammer") || type.equals("gyroscope") || type.equals("screen")) {
                                prevComputer.unlinkModule(type, targetPos);
                            } else {
                                prevComputer.unlinkModule(type);
                            }
                        }
                    }
                    boolean success = computer.linkModule(type, targetPos);
                    if (success) {
                        module.setComputerPos(computer.getBlockPos());
                        module.setChanged();
                        level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                        message(player, Component.literal("Module connected"));
                    }
                }
            }
        } else if (targetBe instanceof com.radiologistics.create.block.ServoMotorBlockEntity module) {
            if (computer.getBlockPos().equals(module.getComputerPos())) {
                computer.unlinkModule("servo_motor", targetPos);
                module.setComputerPos(null);
                module.setRotationRatio(0.0f);
                module.setChanged();
                level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                message(player, Component.literal("Module disconnected"));
            } else {
                if (module.getComputerPos() != null) {
                    BlockEntity prevCompBe = level.getBlockEntity(module.getComputerPos());
                    if (prevCompBe instanceof MainComputerBlockEntity prevComputer) {
                        prevComputer.unlinkModule("servo_motor", targetPos);
                    }
                }
                boolean success = computer.linkModule("servo_motor", targetPos);
                if (success) {
                    module.setComputerPos(computer.getBlockPos());
                    module.setChanged();
                    level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                    message(player, Component.literal("Module connected"));
                }
            }
        } else if (isNetworkController) {
            BlockPos existingPos = computer.getModulePos("network_controller");
            if (targetPos.equals(existingPos)) {
                computer.unlinkModule("network_controller");
                message(player, Component.literal("Module disconnected"));
            } else {
                for (MainComputerBlockEntity activeComp : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
                    if (targetPos.equals(activeComp.getModulePos("network_controller"))) {
                        activeComp.unlinkModule("network_controller");
                    }
                }
                boolean success = computer.linkModule("network_controller", targetPos);
                if (success) {
                    message(player, Component.literal("Module connected"));
                } else {
                    message(player, Component.literal("module already connected").withStyle(ChatFormatting.RED));
                }
            }
        } else if (targetBe instanceof com.radiologistics.create.block.IServoBearing module) {
            boolean isAlreadyLinked = false;
            int existingIndex = -1;
            for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                if ((entry.getKey().startsWith("servo_bearing_") || entry.getKey().equals("servo_bearing")) && entry.getValue().equals(targetPos)) {
                    isAlreadyLinked = true;
                    if (entry.getKey().startsWith("servo_bearing_")) {
                        try {
                            existingIndex = Integer.parseInt(entry.getKey().substring("servo_bearing_".length()));
                        } catch (Exception ignored) {}
                    } else {
                        existingIndex = 0;
                    }
                    break;
                }
            }
            if (isAlreadyLinked) {
                computer.unlinkModule("servo_bearing", targetPos);
                module.setComputerPos(null);
                module.setChanged();
                level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                if (existingIndex >= 0) {
                    message(player, Component.literal("Servo Bearing #" + existingIndex + " disconnected"));
                } else {
                    message(player, Component.literal("Servo Bearing disconnected"));
                }
            } else {
                if (module.getComputerPos() != null) {
                    BlockEntity prevCompBe = level.getBlockEntity(module.getComputerPos());
                    if (prevCompBe instanceof MainComputerBlockEntity prevComputer) {
                        prevComputer.unlinkModule("servo_bearing", targetPos);
                    }
                }
                for (MainComputerBlockEntity activeComp : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
                    activeComp.unlinkModule("servo_bearing", targetPos);
                }
                boolean success = computer.linkModule("servo_bearing", targetPos);
                if (success) {
                    module.setComputerPos(computer.getBlockPos());
                    module.setChanged();
                    level.sendBlockUpdated(targetPos, level.getBlockState(targetPos), level.getBlockState(targetPos), 3);
                    int newIndex = 0;
                    for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                        if (entry.getValue().equals(targetPos) && entry.getKey().startsWith("servo_bearing_")) {
                            try {
                                newIndex = Integer.parseInt(entry.getKey().substring("servo_bearing_".length()));
                            } catch (Exception ignored) {}
                        }
                    }
                    message(player, Component.literal("Servo Bearing #" + newIndex + " connected"));
                }
            }
        } else if (isCannonMount) {
            boolean isAlreadyLinked = false;
            int existingIndex = -1;
            for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                if ((entry.getKey().startsWith("cannon_mount_") || entry.getKey().equals("cannon_mount")) && entry.getValue().equals(targetPos)) {
                    isAlreadyLinked = true;
                    if (entry.getKey().startsWith("cannon_mount_")) {
                        try {
                            existingIndex = Integer.parseInt(entry.getKey().substring("cannon_mount_".length()));
                        } catch (Exception ignored) {}
                    } else {
                        existingIndex = 0;
                    }
                    break;
                }
            }
            if (isAlreadyLinked) {
                computer.unlinkModule("cannon_mount", targetPos);
                if (existingIndex >= 0) {
                    message(player, Component.literal("Cannon #" + existingIndex + " disconnected"));
                } else {
                    message(player, Component.literal("Cannon disconnected"));
                }
            } else {
                for (MainComputerBlockEntity activeComp : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
                    activeComp.unlinkModule("cannon_mount", targetPos);
                }
                boolean success = computer.linkModule("cannon_mount", targetPos);
                if (success) {
                    int newIndex = 0;
                    for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                        if (entry.getValue().equals(targetPos) && entry.getKey().startsWith("cannon_mount_")) {
                            try {
                                newIndex = Integer.parseInt(entry.getKey().substring("cannon_mount_".length()));
                            } catch (Exception ignored) {}
                        }
                    }
                    message(player, Component.literal("Cannon #" + newIndex + " connected"));
                }
            }
        } else if (targetBe instanceof FlapDisplayBlockEntity || targetBe instanceof NixieTubeBlockEntity) {
            if (computer.isDisplayBoardLinked(targetPos)) {
                computer.unlinkDisplayBoard(targetPos);
                message(player, Component.literal("Module disconnected"));
            } else {
                computer.linkDisplayBoard(targetPos);
                message(player, Component.literal("Module connected"));
            }
        } else if (targetBe instanceof SmartOpticalSensorBlockEntity) {
            if (computer.isModuleLinked(targetPos)) {
                computer.unlinkModule("display_link", targetPos);
                message(player, Component.literal("Module disconnected"));
            } else {
                computer.linkModule("display_link", targetPos);
                message(player, Component.literal("Module connected"));
            }
        } else if (targetBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) {
            boolean isAlreadyLinked = false;
            for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                if ((entry.getKey().startsWith("display_link_") || entry.getKey().equals("display_link")) && entry.getValue().equals(targetPos)) {
                    isAlreadyLinked = true;
                    break;
                }
            }
            if (isAlreadyLinked) {
                computer.unlinkModule("display_link", targetPos);
                message(player, Component.literal("Module disconnected"));
            } else {
                dl.target(computer.getBlockPos());
                dl.setChanged();
                dl.getLevel().sendBlockUpdated(targetPos, dl.getBlockState(), dl.getBlockState(), 3);
                computer.linkModule("display_link", targetPos);
                com.radiologistics.create.block.DisplayLinkHelper.initAndGather(level, dl);
                message(player, Component.literal("Module connected"));
            }
        } else if (isCamera) {
            boolean isAlreadyLinked = false;
            int existingIndex = -1;
            for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                if ((entry.getKey().startsWith("camera_") || entry.getKey().equals("camera")) && entry.getValue().equals(targetPos)) {
                    isAlreadyLinked = true;
                    if (entry.getKey().startsWith("camera_")) {
                        try {
                            existingIndex = Integer.parseInt(entry.getKey().substring("camera_".length()));
                        } catch (Exception ignored) {}
                    } else {
                        existingIndex = 0;
                    }
                    break;
                }
            }
            if (isAlreadyLinked) {
                computer.unlinkModule("camera", targetPos);
                if (existingIndex >= 0) {
                    message(player, Component.literal("Camera #" + existingIndex + " disconnected"));
                } else {
                    message(player, Component.literal("Camera disconnected"));
                }
            } else {
                for (MainComputerBlockEntity activeComp : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
                    activeComp.unlinkModule("camera", targetPos);
                }
                boolean success = computer.linkModule("camera", targetPos);
                if (success) {
                    int newIndex = 0;
                    for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                        if (entry.getValue().equals(targetPos) && entry.getKey().startsWith("camera_")) {
                            try {
                                newIndex = Integer.parseInt(entry.getKey().substring("camera_".length()));
                            } catch (Exception ignored) {}
                        }
                    }
                    message(player, Component.literal("Camera #" + newIndex + " connected"));
                }
            }
        }
    }


    public static boolean isNetworkFilterer(Level level, BlockPos pos) {
        if (pos == null || level == null) return false;
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null && be.getClass().getName().equals("com.happysg.radar.block.controller.networkcontroller.NetworkFiltererBlockEntity")) {
            return true;
        }
        net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        return id.getNamespace().equals("create_radar") && id.getPath().equals("network_filterer");
    }

}
