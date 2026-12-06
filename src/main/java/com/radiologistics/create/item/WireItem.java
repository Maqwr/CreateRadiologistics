package com.radiologistics.create.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.radiologistics.create.block.MainComputerBlockEntity;
import com.radiologistics.create.block.BaseModuleBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import java.util.Map;

public class WireItem extends Item {
    public WireItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        boolean isShiftDown = false;
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            isShiftDown = ClientHelper.isShiftDown();
        }

        if (isShiftDown) {
            String key = "tooltip.radiologistics.wire";
            String translated = net.minecraft.network.chat.Component.translatable(key).getString();
            if (!translated.equals(key)) {
                for (String line : translated.split("\n")) {
                    tooltipComponents.add(ModBlockItem.parseFormatting(line));
                }
            }
        } else {
            tooltipComponents.add(Component.translatable("tooltip.radiologistics.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return super.useOn(context);
        }

        BlockPos targetPos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        BlockEntity targetBe = context.getLevel().getBlockEntity(targetPos);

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

        boolean isNetworkController = isNetworkFilterer(context.getLevel(), targetPos);
        boolean isComputer = targetBe instanceof MainComputerBlockEntity;
        boolean isModule = targetBe instanceof BaseModuleBlockEntity || targetBe instanceof com.radiologistics.create.block.ServoMotorBlockEntity || targetBe instanceof com.radiologistics.create.block.IServoBearing || isCannonMount;
        boolean isDisplay = targetBe instanceof FlapDisplayBlockEntity;
        boolean isNixie = targetBe instanceof NixieTubeBlockEntity;
        boolean isDisplayLink = targetBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;

        if (!isComputer && !isModule && !isDisplay && !isNixie && !isDisplayLink && !isCamera && !isNetworkController) {
            return super.useOn(context);
        }

        net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();

        if (!tag.contains("SelectedPos")) {
            BlockPos selectPos = null;
            if (isComputer) {
                selectPos = targetPos;
            } else if (targetBe instanceof BaseModuleBlockEntity) {
                selectPos = ((BaseModuleBlockEntity) targetBe).getComputerPos();
            } else if (targetBe instanceof com.radiologistics.create.block.ServoMotorBlockEntity) {
                selectPos = ((com.radiologistics.create.block.ServoMotorBlockEntity) targetBe).getComputerPos();
            } else if (targetBe instanceof com.radiologistics.create.block.IServoBearing) {
                selectPos = ((com.radiologistics.create.block.IServoBearing) targetBe).getComputerPos();
            } else if (isCannonMount || isCamera || isNetworkController) {
                selectPos = findComputerLinkedTo(targetPos);
            } else {
                selectPos = findLinkingComputer(context.getLevel(), targetPos);
            }

            if (selectPos == null) {
                selectPos = targetPos;
            }

            final BlockPos toSelect = selectPos;
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                t.putLong("SelectedPos", toSelect.asLong());
            });
            if (!context.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("Computer selected"), true);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        BlockPos selectedPos = BlockPos.of(tag.getLong("SelectedPos"));

        if (selectedPos.equals(targetPos)) {
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                t.remove("SelectedPos");
                t.remove("LinkedComputer");
            });
            if (!context.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("Selection cleared"), true);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        BlockEntity selectedBe = context.getLevel().getBlockEntity(selectedPos);
        if (!(selectedBe instanceof MainComputerBlockEntity computer)) {
            if (isComputer && targetBe instanceof MainComputerBlockEntity targetComputer) {
                net.minecraft.world.phys.Vec3 computerWorldPos = MainComputerBlockEntity.getWorldPos(context.getLevel(), targetComputer.getBlockPos());
                net.minecraft.world.phys.Vec3 targetWorldPos = MainComputerBlockEntity.getWorldPos(context.getLevel(), selectedPos);
                double distSq = computerWorldPos.distanceToSqr(targetWorldPos);
                if (distSq > 100.0) {
                    if (!context.getLevel().isClientSide()) {
                        player.displayClientMessage(Component.literal("too far").withStyle(ChatFormatting.RED), true);
                    }
                    return InteractionResult.FAIL;
                }
                if (!context.getLevel().isClientSide()) {
                    connectOrDisconnect(context.getLevel(), targetComputer, selectedPos, player);
                }
                net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                    t.putLong("SelectedPos", targetPos.asLong());
                });
                return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
            }

            BlockPos selectPos = null;
            if (isComputer) {
                selectPos = targetPos;
            } else if (targetBe instanceof BaseModuleBlockEntity bmbe) {
                selectPos = bmbe.getComputerPos();
            } else if (targetBe instanceof com.radiologistics.create.block.ServoMotorBlockEntity smbe) {
                selectPos = smbe.getComputerPos();
            } else if (targetBe instanceof com.radiologistics.create.block.IServoBearing sbbe) {
                selectPos = sbbe.getComputerPos();
            } else if (isCannonMount || isCamera || isNetworkController) {
                selectPos = findComputerLinkedTo(targetPos);
            } else {
                selectPos = findLinkingComputer(context.getLevel(), targetPos);
            }
            if (selectPos == null) {
                selectPos = targetPos;
            }
            final BlockPos toSelect = selectPos;
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                t.putLong("SelectedPos", toSelect.asLong());
            });
            if (!context.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("Computer selected"), true);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        if (isComputer) {
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                t.putLong("SelectedPos", targetPos.asLong());
            });
            if (!context.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("Computer selected"), true);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        net.minecraft.world.phys.Vec3 computerWorldPos = MainComputerBlockEntity.getWorldPos(context.getLevel(), computer.getBlockPos());
        net.minecraft.world.phys.Vec3 targetWorldPos = MainComputerBlockEntity.getWorldPos(context.getLevel(), targetPos);
        double distSq = computerWorldPos.distanceToSqr(targetWorldPos);
        if (distSq > 100.0) {
            if (!context.getLevel().isClientSide()) {
                player.displayClientMessage(Component.literal("too far").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }

        if (!context.getLevel().isClientSide()) {
            connectOrDisconnect(context.getLevel(), computer, targetPos, player);
        }

        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    private void connectOrDisconnect(net.minecraft.world.level.Level level, MainComputerBlockEntity computer, BlockPos targetPos, Player player) {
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
                    player.displayClientMessage(Component.literal("Module disconnected"), true);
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
                        player.displayClientMessage(Component.literal("Module connected"), true);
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
                player.displayClientMessage(Component.literal("Module disconnected"), true);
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
                    player.displayClientMessage(Component.literal("Module connected"), true);
                }
            }
        } else if (isNetworkController) {
            BlockPos existingPos = computer.getModulePos("network_controller");
            if (targetPos.equals(existingPos)) {
                computer.unlinkModule("network_controller");
                player.displayClientMessage(Component.literal("Module disconnected"), true);
            } else {
                for (MainComputerBlockEntity activeComp : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
                    if (targetPos.equals(activeComp.getModulePos("network_controller"))) {
                        activeComp.unlinkModule("network_controller");
                    }
                }
                boolean success = computer.linkModule("network_controller", targetPos);
                if (success) {
                    player.displayClientMessage(Component.literal("Module connected"), true);
                } else {
                    player.displayClientMessage(Component.literal("module already connected").withStyle(ChatFormatting.RED), true);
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
                    player.displayClientMessage(Component.literal("Servo Bearing #" + existingIndex + " disconnected"), true);
                } else {
                    player.displayClientMessage(Component.literal("Servo Bearing disconnected"), true);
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
                    player.displayClientMessage(Component.literal("Servo Bearing #" + newIndex + " connected"), true);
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
                    player.displayClientMessage(Component.literal("Cannon #" + existingIndex + " disconnected"), true);
                } else {
                    player.displayClientMessage(Component.literal("Cannon disconnected"), true);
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
                    player.displayClientMessage(Component.literal("Cannon #" + newIndex + " connected"), true);
                }
            }
        } else if (targetBe instanceof FlapDisplayBlockEntity || targetBe instanceof NixieTubeBlockEntity) {
            if (computer.isDisplayBoardLinked(targetPos)) {
                computer.unlinkDisplayBoard(targetPos);
                player.displayClientMessage(Component.literal("Module disconnected"), true);
            } else {
                computer.linkDisplayBoard(targetPos);
                player.displayClientMessage(Component.literal("Module connected"), true);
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
                player.displayClientMessage(Component.literal("Module disconnected"), true);
            } else {
                dl.target(computer.getBlockPos());
                dl.setChanged();
                dl.getLevel().sendBlockUpdated(targetPos, dl.getBlockState(), dl.getBlockState(), 3);
                computer.linkModule("display_link", targetPos);
                com.radiologistics.create.block.DisplayLinkHelper.initAndGather(level, dl);
                player.displayClientMessage(Component.literal("Module connected"), true);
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
                    player.displayClientMessage(Component.literal("Camera #" + existingIndex + " disconnected"), true);
                } else {
                    player.displayClientMessage(Component.literal("Camera disconnected"), true);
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
                    player.displayClientMessage(Component.literal("Camera #" + newIndex + " connected"), true);
                }
            }
        }
    }

    public static boolean isNetworkFilterer(net.minecraft.world.level.Level level, BlockPos pos) {
        if (pos == null || level == null) return false;
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null && be.getClass().getName().equals("com.happysg.radar.block.controller.networkcontroller.NetworkFiltererBlockEntity")) {
            return true;
        }
        net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        return id.getNamespace().equals("create_radar") && id.getPath().equals("network_filterer");
    }

    private BlockPos findLinkingComputer(net.minecraft.world.level.Level level, BlockPos targetPos) {
        int radius = 16;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos checkPos = targetPos.offset(x, y, z);
                    BlockEntity checkBe = level.getBlockEntity(checkPos);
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

    private BlockPos findComputerLinkedTo(BlockPos pos) {
        for (MainComputerBlockEntity computer : com.radiologistics.create.radio.RadioNetworkManager.activeComputers) {
            if (pos.equals(computer.getModulePos("cannon_mount"))) {
                return computer.getBlockPos();
            }
            if (pos.equals(computer.getModulePos("network_controller"))) {
                return computer.getBlockPos();
            }
            for (Map.Entry<String, BlockPos> entry : computer.getLinkedModules().entrySet()) {
                if (pos.equals(entry.getValue())) {
                    return computer.getBlockPos();
                }
            }
        }
        return null;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();
        if (tag.contains("SelectedPos") || tag.contains("LinkedComputer")) {
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, stack, t -> {
                t.remove("SelectedPos");
                t.remove("LinkedComputer");
            });
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.literal("Selection cleared"), true);
            }
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }
}
