package com.radiologistics.create.gui;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.network.PlayerLinkManager;
import com.radiologistics.create.registry.ModItems;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.BaseModuleBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;

@EventBusSubscriber(modid = Radiologistics.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class LinkOutlineRenderer {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        BlockPos wireSelectedPos = getWireSelectedPos(main);
        if (wireSelectedPos == null) {
            wireSelectedPos = getWireSelectedPos(off);
        }

        if (wireSelectedPos != null) {
            Set<BlockPos> group = findConnectedGroup(player.level(), wireSelectedPos);
            for (BlockPos pos : group) {
                renderOutline(player, pos);
            }
            renderTextDisplays(event, player, wireSelectedPos);
            return;
        }

        BlockPos targetPos = PlayerLinkManager.getClientPendingLink();
        if (targetPos != null) {
            boolean holdingModule = isModuleItem(main) || isModuleItem(off);
            if (holdingModule) {
                renderOutline(player, targetPos);
                renderTextDisplays(event, player, targetPos);
            }
            return;
        }

        BlockPos linkedPos = getLinkedComputerPos(main);
        if (linkedPos == null) {
            linkedPos = getLinkedComputerPos(off);
        }

        if (linkedPos != null) {
            renderOutline(player, linkedPos);
            renderTextDisplays(event, player, linkedPos);
        }
    }

    private static void renderTextDisplays(RenderLevelStageEvent event, Player player, BlockPos startPos) {
        net.minecraft.world.level.Level level = player.level();
        net.minecraft.world.level.block.entity.BlockEntity startBe = level.getBlockEntity(startPos);
        BlockPos computerPos = null;

        if (startBe instanceof MainComputerBlockEntity) {
            computerPos = startPos;
        } else if (startBe instanceof com.radiologistics.create.block.IComputerLinkable module) {
            computerPos = module.getComputerPos();
        } else {
            computerPos = findLinkingComputer(level, startPos);
        }

        if (computerPos != null) {
            net.minecraft.world.level.block.entity.BlockEntity compBe = level.getBlockEntity(computerPos);
            if (compBe instanceof MainComputerBlockEntity computer) {
                for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                    String key = entry.getKey();
                    if (key.startsWith("servo_motor_")) {
                        BlockPos servoPos = entry.getValue();
                        String indexStr = key.substring("servo_motor_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), servoPos, indexStr);
                    } else if (key.startsWith("gyroscope_")) {
                        BlockPos gyroPos = entry.getValue();
                        String indexStr = key.substring("gyroscope_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), gyroPos, indexStr);
                    } else if (key.startsWith("screen_")) {
                        BlockPos screenPos = entry.getValue();
                        String indexStr = key.substring("screen_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), screenPos, indexStr);
                    } else if (key.startsWith("display_link_")) {
                        BlockPos dlPos = entry.getValue();
                        String indexStr = key.substring("display_link_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), dlPos, indexStr);
                    } else if (key.startsWith("camera_")) {
                        BlockPos camPos = entry.getValue();
                        String indexStr = key.substring("camera_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), camPos, indexStr);
                    } else if (key.startsWith("cannon_mount_")) {
                        BlockPos cmPos = entry.getValue();
                        String indexStr = key.substring("cannon_mount_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), cmPos, indexStr);
                    } else if (key.startsWith("servo_bearing_")) {
                        BlockPos sbPos = entry.getValue();
                        String indexStr = key.substring("servo_bearing_".length());
                        renderTextBillboard(event.getPoseStack(), event.getCamera(), sbPos, indexStr);
                    }
                }
            }
        }
    }

    private static void renderTextBillboard(PoseStack poseStack, net.minecraft.client.Camera camera, BlockPos pos, String text) {
        double rx = pos.getX() + 0.5;
        double ry = pos.getY() + 1.2;
        double rz = pos.getZ() + 0.5;

        net.minecraft.client.renderer.MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        net.minecraft.client.renderer.debug.DebugRenderer.renderFloatingText(
            poseStack,
            bufferSource,
            text,
            rx,
            ry,
            rz,
            0xFFFFFFFF,
            0.02f,
            true,
            0.0f,
            true
        );
        bufferSource.endBatch();
    }

    private static BlockPos getWireSelectedPos(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() == ModItems.WIRE.get()) {
            net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (customData != null) {
                net.minecraft.nbt.CompoundTag tag = customData.copyTag();
                if (tag.contains("SelectedPos")) {
                    return BlockPos.of(tag.getLong("SelectedPos"));
                }
            }
        }
        return null;
    }

    private static BlockPos getLinkedComputerPos(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() == ModItems.WIRE.get() || stack.getItem() == ModItems.PILOT_HELMET.get()) {
            net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (customData != null) {
                net.minecraft.nbt.CompoundTag tag = customData.copyTag();
                if (tag.contains("LinkedComputer")) {
                    return BlockPos.of(tag.getLong("LinkedComputer"));
                }
            }
        }
        return null;
    }

    private static Set<BlockPos> findConnectedGroup(net.minecraft.world.level.Level level, BlockPos startPos) {
        Set<BlockPos> group = new HashSet<>();
        group.add(startPos);

        net.minecraft.world.level.block.entity.BlockEntity startBe = level.getBlockEntity(startPos);
        BlockPos computerPos = null;

        if (startBe instanceof MainComputerBlockEntity) {
            computerPos = startPos;
        } else if (startBe instanceof com.radiologistics.create.block.IComputerLinkable module) {
            computerPos = module.getComputerPos();
        } else {
            computerPos = findLinkingComputer(level, startPos);
        }

        if (computerPos != null) {
            group.add(computerPos);
            net.minecraft.world.level.block.entity.BlockEntity compBe = level.getBlockEntity(computerPos);
            if (compBe instanceof MainComputerBlockEntity computer) {
                group.addAll(computer.getLinkedModules().values());
                if (computer.getDisplayLinkPos() != null) {
                    group.add(computer.getDisplayLinkPos());
                }
            }
        }

        return group;
    }

    private static BlockPos findLinkingComputer(net.minecraft.world.level.Level level, BlockPos targetPos) {
        int radius = 16;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos checkPos = targetPos.offset(x, y, z);
                    net.minecraft.world.level.block.entity.BlockEntity checkBe = level.getBlockEntity(checkPos);
                    if (checkBe instanceof MainComputerBlockEntity computer) {
                        if (computer.isDisplayBoardLinked(targetPos)) {
                            return checkPos;
                        }
                        if (targetPos.equals(computer.getDisplayLinkPos())) {
                            return checkPos;
                        }
                        for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                            if (targetPos.equals(entry.getValue())) {
                                return checkPos;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private static void renderOutline(Player player, BlockPos pos) {
        net.minecraft.world.level.block.state.BlockState state = player.level().getBlockState(pos);
        AABB aabb;
        if (!state.isAir()) {
            net.minecraft.world.phys.shapes.VoxelShape shape = state.getShape(player.level(), pos);
            if (!shape.isEmpty()) {
                aabb = shape.bounds().move(pos);
            } else {
                aabb = new AABB(pos);
            }
        } else {
            aabb = new AABB(pos);
        }
        net.createmod.catnip.outliner.Outliner.getInstance().showAABB(pos, aabb, 2)
            .colored(0xFFFFCD74)
            .lineWidth(0.0625f);
    }

    private static boolean isNetworkFiltererItem(net.minecraft.world.item.Item item) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals("create_radar") && id.getPath().equals("network_filterer");
    }

    private static boolean isModuleItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var item = stack.getItem();
        return item == ModItems.REDSTONE_LINK_MODULE.get()
            || item == ModItems.MEMORY_MODULE.get()
            || item == ModItems.GYROSCOPE_SENSOR.get()
            || item == ModItems.ANTENNA.get()
            || item == ModItems.JAMMER.get()
            || item == ModItems.AUDIO_MODULE.get()
            || item == ModItems.TRANSPARENT_SCREEN.get()
            || item == ModItems.SERVO_MOTOR.get()
            || isNetworkFiltererItem(item);
    }
}
